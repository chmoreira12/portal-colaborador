package br.com.portalcolaborador.identidade;

import java.time.*;
import java.util.*;
import org.junit.jupiter.api.*;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.system.*;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;
import org.testcontainers.junit.jupiter.*;
import org.testcontainers.postgresql.PostgreSQLContainer;
import br.com.portalcolaborador.identidade.autenticacao.*;
import br.com.portalcolaborador.identidade.conta.*;
import br.com.portalcolaborador.identidade.convite.Senhas;
import br.com.portalcolaborador.identidade.jwt.ChavesAssinatura;
import br.com.portalcolaborador.identidade.sessao.*;
import static org.assertj.core.api.Assertions.*;

@SpringBootTest @ActiveProfiles("test") @Testcontainers @ExtendWith(OutputCaptureExtension.class)
@Import(ConfiguracaoTesteSessoes.class)
class SessoesSegurancaIT {
    @Container @ServiceConnection static final PostgreSQLContainer postgres=new PostgreSQLContainer("postgres:18.7")
        .withDatabaseName("sessoes_seguranca").withUsername("teste").withPassword(UUID.randomUUID().toString());
    @Autowired br.com.portalcolaborador.identidade.continuidade.ContinuidadeAdministrativa continuity;
    @Autowired FluxoSessoes fluxo;@Autowired AutenticacaoCredenciais autenticacao;@Autowired TransacaoSessoes transacao;
    @Autowired ProtecaoPessoa protecao;@Autowired ContaRepository contas;@Autowired Senhas senhas;
    @Autowired JdbcTemplate jdbc;@Autowired PlatformTransactionManager manager;@Autowired javax.sql.DataSource dataSource;
    @Autowired ConfiguracaoTesteSessoes.RelogioTeste clock;@Autowired ConfiguracaoTesteSessoes.AssinadorTeste assinador;
    @Autowired br.com.portalcolaborador.identidade.quarentena.QuarentenaStore quarentena;
    @Autowired br.com.portalcolaborador.identidade.recuperacao.TransacaoRecuperacao recuperacao;
    @Autowired br.com.portalcolaborador.identidade.inbox.Inbox inbox;
    @Autowired br.com.portalcolaborador.identidade.provisionamento.ContratoCadastro contrato;
    @Autowired io.micrometer.core.instrument.MeterRegistry registry;
    @Autowired ChavesAssinatura keys;@Autowired TokensRefresh refresh;
    private UUID pessoa,conta;private String email,hash;private final List<String> segredos=new ArrayList<>();
    private char[] senha() {return " Uma frase de sessão com ação 98! ".toCharArray();}
    @BeforeEach void preparar() {
        clock.definir(Instant.parse("2026-12-14T12:00:00Z"));assinador.falhar=false;assinador.observar=()->{};
        pessoa=UUID.randomUUID();email=pessoa+"@empresa.example.com";hash=senhas.codificar(senha());
        conta=criar(pessoa,email,Papel.GERENTE);
    }
    private UUID criar(UUID pessoa,String email,Papel papel) {
        return new TransactionTemplate(manager).execute(status->{
            protecao.bloquear(pessoa);var c=contas.saveAndFlush(new Conta(pessoa,email,papel,SituacaoCadastral.ATIVO,1));
            jdbc.update("INSERT INTO credenciais(conta_id,senha_hash,criada_em) VALUES (?,?,?)",c.getId(),hash,java.sql.Timestamp.from(clock.instant()));
            jdbc.update("UPDATE contas SET estado_ativacao='ATIVA',versao=versao+1 WHERE id=?",c.getId());return c.getId();
        });
    }
    @AfterEach void limpar(CapturedOutput logs) {
        try {
            assertThat(logs.getAll().contains(hash)).isFalse();assertThat(logs.getAll().contains(email)).isFalse();assertThat(logs.getAll().contains(new String(senha()))).isFalse();
            for(var secret:segredos) {assertThat(logs.getAll().contains(secret)).isFalse();}
        } finally {
            jdbc.update("DELETE FROM auditoria_sessoes");jdbc.update("DELETE FROM auditoria_recuperacao");jdbc.update("DELETE FROM refresh_tokens");jdbc.update("DELETE FROM sessoes");
            jdbc.update("DELETE FROM ocorrencias_kafka");jdbc.update("DELETE FROM quarentenas_pessoa");jdbc.update("DELETE FROM eventos_inbox");jdbc.update("DELETE FROM contas");jdbc.update("DELETE FROM restricoes_pessoa");jdbc.update("DELETE FROM protecoes_pessoa");
        }
    }
    private EmissaoSessao login() {return proteger(fluxo.autenticar(email,senha()));}
    private EmissaoSessao proteger(EmissaoSessao e) {segredos.add(e.accessToken());segredos.add(e.refreshToken());return e;}
    private long total(String table) {return jdbc.queryForObject("SELECT count(*) FROM "+table,Long.class);}
    @Test void shouldCreateIndependentSessionsAndStoreOnlyRefreshHashesAfterRealAuthentication() throws Exception {
        var first=login();var second=login();assertThat(first.sessaoId()).isNotEqualTo(second.sessaoId());assertThat(total("sessoes")).isEqualTo(2);assertThat(total("refresh_tokens")).isEqualTo(2);
        assertThat(jdbc.queryForObject("SELECT token_hash=? AND versao_credencial=(SELECT versao FROM credenciais WHERE conta_id=s.conta_id) FROM refresh_tokens t JOIN sessoes s ON s.id=t.sessao_id WHERE s.id=?",Boolean.class,refresh.hash(first.refreshToken()),first.sessaoId())).isTrue();
        assertThat(first.toString()).isEqualTo("EMISSAO_PROTEGIDA");assertThat(first.expiraAccessEm()).isEqualTo(clock.instant().plusSeconds(300));
        var claims=com.nimbusds.jwt.SignedJWT.parse(first.accessToken()).getJWTClaimsSet();
        assertThat(claims.getSubject()).isEqualTo(pessoa.toString());assertThat(claims.getStringClaim("sid")).isEqualTo(first.sessaoId().toString());
        var publicKeys=com.nimbusds.jose.jwk.JWKSet.parse(keys.jwks());var key=(com.nimbusds.jose.jwk.RSAKey)publicKeys.getKeyByKeyId("teste");
        assertThat(com.nimbusds.jwt.SignedJWT.parse(first.accessToken()).verify(new com.nimbusds.jose.crypto.RSASSAVerifier(key))).isTrue();
        assertThat(total("auditoria_sessoes")).isEqualTo(4);
        var cp=UUID.randomUUID();var ce=cp+"@empresa.example.com";criar(cp,ce,Papel.COLABORADOR);
        var employee=proteger(fluxo.autenticar(ce,senha()));assertThat(com.nimbusds.jwt.SignedJWT.parse(employee.accessToken()).getJWTClaimsSet().getStringListClaim("roles")).containsExactly("COLABORADOR");
    }
    @Test void shouldRejectStaleCredentialAndSecurityStateBetweenAuthenticationAndCreation() {
        var snapshot=autenticacao.autenticar(email,senha());
        jdbc.update("UPDATE credenciais SET senha_hash=? WHERE conta_id=?",senhas.codificar("Outra frase segura de teste 94!".toCharArray()),conta);
        assertThatThrownBy(()->transacao.criar(snapshot)).isInstanceOf(CredenciaisInvalidasException.class);assertThat(total("sessoes")).isZero();
        var current=autenticacao.autenticar(email,"Outra frase segura de teste 94!".toCharArray());
        protecao.restringir(pessoa,UUID.randomUUID(),TipoRestricao.SEGURANCA,1);
        assertThatThrownBy(()->transacao.criar(current)).isInstanceOf(CredenciaisInvalidasException.class);assertThat(total("sessoes")).isZero();
    }
    @Test void shouldRollbackSessionRefreshAndAuditOnPersistenceOrSignatureFailure() {
        for(String table:List.of("refresh_tokens","auditoria_sessoes")) {
            var condition=table.equals("refresh_tokens")?"token_hash IS NULL":"operacao<>'CRIACAO'";
            jdbc.execute("ALTER TABLE "+table+" ADD CONSTRAINT ck_sessao_falha CHECK("+condition+")");
            try {assertThatThrownBy(this::login).isInstanceOf(AutenticacaoIndisponivelException.class).hasNoCause();}
            finally {jdbc.execute("ALTER TABLE "+table+" DROP CONSTRAINT ck_sessao_falha");}
            assertThat(total("sessoes")).isZero();assertThat(total("refresh_tokens")).isZero();
            assertThat(jdbc.queryForObject("SELECT count(*) FROM auditoria_sessoes WHERE resultado='CONCLUIDA'",Long.class)).isZero();
        }
        assinador.falhar=true;
        try {assertThatThrownBy(this::login).isInstanceOf(AutenticacaoIndisponivelException.class).hasNoCause();}
        finally {assinador.falhar=false;}
        assertThat(total("sessoes")).isZero();assertThat(total("refresh_tokens")).isZero();
        assertThat(jdbc.queryForObject("SELECT count(*) FROM auditoria_sessoes WHERE operacao='CRIPTOGRAFIA'",Long.class)).isEqualTo(1);
    }
    @Test void shouldNotCreateSessionForInvalidAuthentication() {
        assertThatThrownBy(()->fluxo.autenticar(email,"uma frase incorreta de teste".toCharArray())).isInstanceOf(CredenciaisInvalidasException.class);
        jdbc.update("UPDATE contas SET situacao_cadastral='INATIVO' WHERE id=?",conta);
        assertThatThrownBy(this::login).isInstanceOf(CredenciaisInvalidasException.class);assertThat(total("sessoes")).isZero();
    }
    @Test void shouldRotateAtomicallyAndKeepHistoryWithSlidingExpiration() {
        var first=login();clock.avancar(Duration.ofDays(1));var next=proteger(fluxo.renovar(first.refreshToken()));
        assertThat(next.sessaoId()).isEqualTo(first.sessaoId());assertThat(next.refreshToken().equals(first.refreshToken())).isFalse();
        assertThat(next.expiraRefreshEm()).isEqualTo(clock.instant().plus(Duration.ofDays(7)));
        assertThat(jdbc.queryForObject("SELECT consumido_em IS NOT NULL FROM refresh_tokens WHERE token_hash=?",Boolean.class,refresh.hash(first.refreshToken()))).isTrue();
        assertThat(jdbc.queryForObject("SELECT count(*) FROM refresh_tokens WHERE sessao_id=?",Long.class,first.sessaoId())).isEqualTo(2);
        assertThat(fluxo.validar(pessoa,first.sessaoId()).papel()).isEqualTo(Papel.GERENTE);
        assertThatThrownBy(()->fluxo.validar(UUID.randomUUID(),first.sessaoId())).isInstanceOf(CredenciaisInvalidasException.class);
    }
    @Test void shouldCommitReuseRevocationEvenForConsumedTokenPastItsOwnExpiryAndPreserveOtherSession() throws Exception {
        var first=login();clock.avancar(Duration.ofDays(6));var next=proteger(fluxo.renovar(first.refreshToken()));var independent=login();clock.avancar(Duration.ofDays(2));
        assertThatThrownBy(()->fluxo.renovar(first.refreshToken())).isInstanceOf(CredenciaisInvalidasException.class).hasNoCause();
        try(var connection=java.sql.DriverManager.getConnection(postgres.getJdbcUrl(),postgres.getUsername(),postgres.getPassword());var statement=connection.prepareStatement("SELECT revogado_em IS NOT NULL AND motivo_revogacao='REFRESH_REUTILIZADO' FROM sessoes WHERE id=?")) {
            statement.setObject(1,first.sessaoId());try(var rows=statement.executeQuery()){assertThat(rows.next()).isTrue();assertThat(rows.getBoolean(1)).isTrue();}
        }
        assertThatThrownBy(()->fluxo.renovar(next.refreshToken())).isInstanceOf(CredenciaisInvalidasException.class);
        assertThatThrownBy(()->fluxo.validar(pessoa,first.sessaoId())).isInstanceOf(CredenciaisInvalidasException.class);
        assertThat(fluxo.validar(pessoa,independent.sessaoId()).sessaoId()).isEqualTo(independent.sessaoId());
        assertThat(jdbc.queryForObject("SELECT count(*) FROM auditoria_sessoes WHERE operacao='REUTILIZACAO'",Long.class)).isEqualTo(1);
    }
    @Test void shouldRejectUnknownExpiredOrRevokedTokensWithoutRevokingUnrelatedSessions() {
        var first=login();var unknown=refresh.gerar();
        assertThatThrownBy(()->fluxo.renovar(unknown.valor())).isInstanceOf(CredenciaisInvalidasException.class);
        assertThatThrownBy(()->fluxo.renovar(null)).isInstanceOf(CredenciaisInvalidasException.class);
        assertThat(fluxo.validar(pessoa,first.sessaoId()).sessaoId()).isEqualTo(first.sessaoId());
        clock.avancar(Duration.ofDays(8));assertThatThrownBy(()->fluxo.renovar(first.refreshToken())).isInstanceOf(CredenciaisInvalidasException.class);
        var second=login();fluxo.revogar(conta,second.sessaoId(),MotivoRevogacao.LOGOUT);
        assertThatThrownBy(()->fluxo.renovar(second.refreshToken())).isInstanceOf(CredenciaisInvalidasException.class);
        assertThat(jdbc.queryForObject("SELECT count(*) FROM auditoria_sessoes WHERE operacao='REUTILIZACAO'",Long.class)).isZero();
    }
    @Test void shouldCapSlidingAndJwtExpirationAtOriginalAbsoluteDeadline() {
        var current=login();var id=current.sessaoId();var deadline=clock.instant().plus(Duration.ofDays(30));
        for(int i=0;i<4;i++){clock.avancar(Duration.ofDays(6));current=proteger(fluxo.renovar(current.refreshToken()));}
        clock.avancar(Duration.ofDays(5).plusHours(23).plusMinutes(59));current=proteger(fluxo.renovar(current.refreshToken()));
        assertThat(current.expiraAccessEm()).isEqualTo(deadline);assertThat(current.expiraRefreshEm()).isEqualTo(deadline);
        assertThat(fluxo.validar(pessoa,id).expiraAbsolutaEm()).isEqualTo(deadline);
        var last=current;clock.avancar(Duration.ofMinutes(1));
        assertThatThrownBy(()->fluxo.renovar(last.refreshToken())).isInstanceOf(CredenciaisInvalidasException.class);
        assertThatThrownBy(()->fluxo.validar(pessoa,id)).isInstanceOf(CredenciaisInvalidasException.class);
    }
    @Test void shouldRollbackConsumedTokenSuccessorAndWindowOnPersistenceOrSignatureFailure() {
        var first=login();var original=clock.instant();clock.avancar(Duration.ofDays(1));
        for(String table:List.of("refresh_tokens","auditoria_sessoes")) {
            var condition=table.equals("refresh_tokens")?"emitido_em=TIMESTAMPTZ '2026-12-14T12:00:00Z'":"NOT(operacao='RENOVACAO' AND resultado='CONCLUIDA')";
            jdbc.execute("ALTER TABLE "+table+" ADD CONSTRAINT ck_renovacao_falha CHECK("+condition+")");
            try{assertThatThrownBy(()->fluxo.renovar(first.refreshToken())).isInstanceOf(AutenticacaoIndisponivelException.class);}
            finally{jdbc.execute("ALTER TABLE "+table+" DROP CONSTRAINT ck_renovacao_falha");}
            assertThat(total("refresh_tokens")).isEqualTo(1);
            assertThat(jdbc.queryForObject("SELECT consumido_em IS NULL FROM refresh_tokens",Boolean.class)).isTrue();
            assertThat(jdbc.queryForObject("SELECT renovado_em FROM sessoes",java.sql.Timestamp.class).toInstant()).isEqualTo(original);
        }
        assinador.falhar=true;try{assertThatThrownBy(()->fluxo.renovar(first.refreshToken())).isInstanceOf(AutenticacaoIndisponivelException.class);}finally{assinador.falhar=false;}
        assertThat(jdbc.queryForObject("SELECT consumido_em IS NULL FROM refresh_tokens",Boolean.class)).isTrue();
        assertThat(proteger(fluxo.renovar(first.refreshToken())).sessaoId()).isEqualTo(first.sessaoId());
    }
    @Test void shouldRevokeIndividuallyAndGloballyWithOwnerIsolationAndAuthenticationFence() {
        var first=login();var second=login();var otherPerson=UUID.randomUUID();var otherEmail=otherPerson+"@empresa.example.com";var otherAccount=criar(otherPerson,otherEmail,Papel.COLABORADOR);
        var other=proteger(fluxo.autenticar(otherEmail,senha()));
        assertThatThrownBy(()->fluxo.revogar(conta,other.sessaoId(),MotivoRevogacao.LOGOUT)).isInstanceOf(CredenciaisInvalidasException.class);
        fluxo.revogar(conta,first.sessaoId(),MotivoRevogacao.LOGOUT);var date=jdbc.queryForObject("SELECT revogado_em FROM sessoes WHERE id=?",java.sql.Timestamp.class,first.sessaoId());
        clock.avancar(Duration.ofMinutes(1));fluxo.revogar(conta,first.sessaoId(),MotivoRevogacao.SEGURANCA);
        assertThat(jdbc.queryForObject("SELECT revogado_em FROM sessoes WHERE id=?",java.sql.Timestamp.class,first.sessaoId())).isEqualTo(date);
        assertThat(jdbc.queryForObject("SELECT motivo_revogacao FROM sessoes WHERE id=?",String.class,first.sessaoId())).isEqualTo("LOGOUT");
        assertThat(fluxo.validar(pessoa,second.sessaoId()).sessaoId()).isEqualTo(second.sessaoId());
        var snapshot=autenticacao.autenticar(email,senha());fluxo.revogarTodas(conta,MotivoRevogacao.LOGOUT_GLOBAL);fluxo.revogarTodas(conta,MotivoRevogacao.LOGOUT_GLOBAL);
        assertThatThrownBy(()->transacao.criar(snapshot)).isInstanceOf(CredenciaisInvalidasException.class);
        assertThatThrownBy(()->fluxo.validar(pessoa,second.sessaoId())).isInstanceOf(CredenciaisInvalidasException.class);
        assertThat(fluxo.validar(otherPerson,other.sessaoId()).contaId()).isEqualTo(otherAccount);
        assertThat(login().sessaoId()).isNotEqualTo(first.sessaoId());
    }
    @Test void shouldRollbackRevocationAndFenceWhenAtomicAuditFails() {
        var first=login();var proof=autenticacao.autenticar(email,senha());
        jdbc.execute("ALTER TABLE auditoria_sessoes ADD CONSTRAINT ck_revogacao_auditoria CHECK(NOT(operacao IN ('REVOGACAO','REVOGACAO_GLOBAL') AND resultado='CONCLUIDA'))");
        try {
            assertThatThrownBy(()->fluxo.revogar(conta,first.sessaoId(),MotivoRevogacao.LOGOUT)).isInstanceOf(AutenticacaoIndisponivelException.class);
            assertThatThrownBy(()->fluxo.revogarTodas(conta,MotivoRevogacao.LOGOUT_GLOBAL)).isInstanceOf(AutenticacaoIndisponivelException.class);
        } finally {jdbc.execute("ALTER TABLE auditoria_sessoes DROP CONSTRAINT ck_revogacao_auditoria");}
        assertThat(fluxo.validar(pessoa,first.sessaoId()).sessaoId()).isEqualTo(first.sessaoId());
        assertThat(jdbc.queryForObject("SELECT revogado_em IS NULL FROM refresh_tokens",Boolean.class)).isTrue();
        assertThat(proteger(transacao.criar(proof)).sessaoId()).isNotEqualTo(first.sessaoId());
        fluxo.revogarTodas(conta,MotivoRevogacao.LOGOUT_GLOBAL);
        assertThat(jdbc.queryForObject("SELECT count(*) FROM sessoes WHERE revogado_em IS NULL",Long.class)).isZero();
    }
    @Test void shouldPreserveAdministrativeContinuityWhileRevokingRestrictedManagerSessions() {
        var first=login();var restriction=UUID.randomUUID();
        assertThatThrownBy(()->continuity.restringirAdministrativamente(pessoa,restriction,TipoRestricao.SEGURANCA,1))
            .isInstanceOf(br.com.portalcolaborador.identidade.continuidade.UltimoGerenteAptoException.class);
        assertThat(fluxo.validar(pessoa,first.sessaoId()).sessaoId()).isEqualTo(first.sessaoId());
        var otherPerson=UUID.randomUUID();criar(otherPerson,otherPerson+"@empresa.example.com",Papel.GERENTE);
        continuity.restringirAdministrativamente(pessoa,restriction,TipoRestricao.SEGURANCA,1);
        assertThatThrownBy(()->fluxo.validar(pessoa,first.sessaoId())).isInstanceOf(CredenciaisInvalidasException.class);
        assertThat(jdbc.queryForObject("SELECT motivo_revogacao FROM sessoes WHERE id=?",String.class,first.sessaoId())).isEqualTo("RESTRICAO");
        assertThat(jdbc.queryForObject("SELECT count(*) FROM auditoria_continuidade WHERE restricao_id=?",Long.class,restriction)).isEqualTo(1);
        jdbc.update("DELETE FROM auditoria_continuidade WHERE restricao_id=?",restriction);
    }
    @Test void shouldRevokeSessionsAtomicallyWithTechnicalRestrictionsAndNotRestoreAfterRemoval() {
        var first=login();var restriction=UUID.randomUUID();protecao.restringir(pessoa,restriction,TipoRestricao.SEGURANCA,1);
        assertThat(jdbc.queryForObject("SELECT motivo_revogacao FROM sessoes WHERE id=?",String.class,first.sessaoId())).isEqualTo("RESTRICAO");
        assertThatThrownBy(()->fluxo.validar(pessoa,first.sessaoId())).isInstanceOf(CredenciaisInvalidasException.class);
        jdbc.update("DELETE FROM restricoes_pessoa WHERE id=?",restriction); // Somente fixture: não é implementação de recuperação.
        assertThatThrownBy(()->fluxo.validar(pessoa,first.sessaoId())).isInstanceOf(CredenciaisInvalidasException.class);
        assertThat(login().sessaoId()).isNotEqualTo(first.sessaoId());
    }
    @Test void shouldQuarantineAndRecoverThroughExistingServicesWithoutRestoringSession() {
        var payload=EventosTeste.evento(UUID.randomUUID(),pessoa,"GERENTE",email,"ATIVO");
        new TransactionTemplate(manager).executeWithoutResult(status->{protecao.bloquear(pessoa);inbox.reservar(contrato.validar(payload));});
        var first=login();var occurrence=quarentena.registrar(new org.apache.kafka.clients.consumer.ConsumerRecord<>(br.com.portalcolaborador.identidade.quarentena.QuarentenaStore.TOPIC,0,0,pessoa.toString(),payload),"PERSISTENCIA_FALHOU");
        quarentena.confirmarDlt(occurrence.id());
        assertThat(jdbc.queryForObject("SELECT motivo_revogacao FROM sessoes WHERE id=?",String.class,first.sessaoId())).isEqualTo("QUARENTENA");
        assertThatThrownBy(this::login).isInstanceOf(CredenciaisInvalidasException.class);
        var pedido=new br.com.portalcolaborador.identidade.recuperacao.PedidoRecuperacao(UUID.randomUUID(),"iam:teste",br.com.portalcolaborador.identidade.recuperacao.PedidoRecuperacao.Motivo.INFRAESTRUTURA_RESTAURADA);
        assertThat(recuperacao.pessoa(pessoa,pedido)).isEqualTo("CONCLUIDA");
        assertThatThrownBy(()->fluxo.validar(pessoa,first.sessaoId())).isInstanceOf(CredenciaisInvalidasException.class);
        assertThat(login().sessaoId()).isNotEqualTo(first.sessaoId());
    }
    @Test void shouldNotExposeResultsBeforeCommitAndPublishMetricsOnlyAfterCommit() {
        var visible=new java.util.concurrent.atomic.AtomicReference<EmissaoSessao>();var before=counter("portal.sessoes.criadas");
        assinador.observar=()->{
            assertThat(visible.get()).isNull();assertThat(org.springframework.transaction.support.TransactionSynchronizationManager.isActualTransactionActive()).isTrue();
            assertThat(counter("portal.sessoes.criadas")).isEqualTo(before);
            try(var connection=java.sql.DriverManager.getConnection(postgres.getJdbcUrl(),postgres.getUsername(),postgres.getPassword());var statement=connection.createStatement();var rows=statement.executeQuery("SELECT count(*) FROM sessoes")) {assertThat(rows.next()).isTrue();assertThat(rows.getLong(1)).isZero();}
            catch(java.sql.SQLException failure){throw new IllegalStateException("CONSULTA_TESTE_FALHOU");}
            org.springframework.transaction.support.TransactionSynchronizationManager.registerSynchronization(new org.springframework.transaction.support.TransactionSynchronization(){@Override public void beforeCommit(boolean readOnly){assertThat(visible.get()).isNull();}});
        };
        var result=login();visible.set(result);assertThat(counter("portal.sessoes.criadas")).isEqualTo(before+1);
        assertThat(registry.getMeters().stream().filter(m->m.getId().getName().startsWith("portal.sessoes") || m.getId().getName().startsWith("portal.autenticacao")).flatMap(m->m.getId().getTags().stream()).map(t->t.getKey()).toList()).allMatch("resultado"::equals);
    }
    private double counter(String name) {var counter=registry.find(name).counter();return counter==null?0:counter.count();}
    @Test void shouldRejectPreviouslyAuthenticatedProofAndSessionAfterCredentialReplacement() {
        var proof=autenticacao.autenticar(email,senha());var first=login();var replacement=senhas.codificar("Outra frase segura de teste 94!".toCharArray());
        new TransactionTemplate(manager).executeWithoutResult(status->{
            jdbc.update("DELETE FROM credenciais WHERE conta_id=?",conta);
            jdbc.update("INSERT INTO credenciais(conta_id,senha_hash,criada_em) VALUES (?,?,?)",conta,replacement,java.sql.Timestamp.from(clock.instant()));
        });
        assertThatThrownBy(()->transacao.criar(proof)).isInstanceOf(CredenciaisInvalidasException.class);
        assertThatThrownBy(()->fluxo.validar(pessoa,first.sessaoId())).isInstanceOf(CredenciaisInvalidasException.class);
        assertThatThrownBy(()->fluxo.renovar(first.refreshToken())).isInstanceOf(CredenciaisInvalidasException.class);
        assertThat(jdbc.queryForObject("SELECT motivo_revogacao FROM sessoes WHERE id=?",String.class,first.sessaoId())).isEqualTo("CREDENCIAL_ALTERADA");
    }

    private List<String> disputar(java.util.concurrent.Callable<String> first,java.util.concurrent.Callable<String> second) throws Exception {
        var pool=java.util.concurrent.Executors.newFixedThreadPool(2);var ready=new java.util.concurrent.CountDownLatch(2);var start=new java.util.concurrent.CountDownLatch(1);
        try(var owner=dataSource.getConnection()) {
            owner.setAutoCommit(false);try(var statement=owner.prepareStatement("SELECT pessoa_id FROM protecoes_pessoa WHERE pessoa_id=? FOR UPDATE")) {
                statement.setObject(1,pessoa);try(var rows=statement.executeQuery()){assertThat(rows.next()).isTrue();}
            }
            var futures=new ArrayList<java.util.concurrent.Future<String>>();
            for(var job:List.of(first,second)) {futures.add(pool.submit(()->{ready.countDown();if(!start.await(7,java.util.concurrent.TimeUnit.SECONDS)){throw new IllegalStateException("LATCH_TIMEOUT");}return job.call();}));}
            assertThat(ready.await(7,java.util.concurrent.TimeUnit.SECONDS)).isTrue();start.countDown();
            org.awaitility.Awaitility.await().atMost(Duration.ofSeconds(8)).until(()->jdbc.queryForObject("SELECT count(*) FROM pg_stat_activity WHERE wait_event_type='Lock' AND query LIKE 'SELECT pessoa_id FROM protecoes_pessoa%'",Long.class)==2);
            owner.commit();var results=new ArrayList<String>();for(var future:futures){results.add(future.get(20,java.util.concurrent.TimeUnit.SECONDS));}return results;
        } finally {pool.shutdownNow();assertThat(pool.awaitTermination(15,java.util.concurrent.TimeUnit.SECONDS)).isTrue();}
    }
    private String tentarRenovar(String token) {try{proteger(fluxo.renovar(token));return "RENOVADA";}catch(CredenciaisInvalidasException invalid){return "INVALIDA";}}
    private String tentarCriar(IdentidadeAutenticada proof) {try{proteger(transacao.criar(proof));return "CRIADA";}catch(CredenciaisInvalidasException invalid){return "INVALIDA";}}
    @Test void shouldSerializeConcurrentRefreshAndCommitReuseRevocation() throws Exception {
        var first=login();var results=disputar(()->tentarRenovar(first.refreshToken()),()->tentarRenovar(first.refreshToken()));
        assertThat(results).containsExactlyInAnyOrder("RENOVADA","INVALIDA");
        assertThat(jdbc.queryForObject("SELECT motivo_revogacao FROM sessoes WHERE id=?",String.class,first.sessaoId())).isEqualTo("REFRESH_REUTILIZADO");
        assertThat(jdbc.queryForObject("SELECT count(*) FROM refresh_tokens WHERE revogado_em IS NULL",Long.class)).isZero();
        assertThat(jdbc.queryForObject("SELECT count(*) FROM auditoria_sessoes WHERE operacao='REUTILIZACAO'",Long.class)).isEqualTo(1);
    }
    @Test void shouldSerializeConcurrentRefreshAndIndividualRevocation() throws Exception {
        var first=login();var results=disputar(()->tentarRenovar(first.refreshToken()),()->{fluxo.revogar(conta,first.sessaoId(),MotivoRevogacao.LOGOUT);return "REVOGADA";});
        assertThat(results).contains("REVOGADA");assertThat(results.stream().filter(r->r.equals("RENOVADA") || r.equals("INVALIDA")).count()).isEqualTo(1);
        assertThatThrownBy(()->fluxo.validar(pessoa,first.sessaoId())).isInstanceOf(CredenciaisInvalidasException.class);
        assertThat(jdbc.queryForObject("SELECT count(*) FROM refresh_tokens WHERE revogado_em IS NULL",Long.class)).isZero();
    }
    @Test void shouldSerializeCreationAndGlobalRevocationUsingAccountFence() throws Exception {
        login();var snapshot=autenticacao.autenticar(email,senha());
        var results=disputar(()->tentarCriar(snapshot),()->{fluxo.revogarTodas(conta,MotivoRevogacao.LOGOUT_GLOBAL);return "GLOBAL";});
        assertThat(results).contains("GLOBAL");assertThat(results.stream().filter(r->r.equals("CRIADA") || r.equals("INVALIDA")).count()).isEqualTo(1);
        assertThat(jdbc.queryForObject("SELECT count(*) FROM sessoes WHERE revogado_em IS NULL",Long.class)).isZero();
        assertThatThrownBy(()->transacao.criar(snapshot)).isInstanceOf(CredenciaisInvalidasException.class);
    }
    @Test void shouldSerializeCreationAndTechnicalRestriction() throws Exception {
        var snapshot=autenticacao.autenticar(email,senha());
        var results=disputar(()->tentarCriar(snapshot),()->{protecao.restringir(pessoa,UUID.randomUUID(),TipoRestricao.SEGURANCA,1);return "RESTRITA";});
        assertThat(results).contains("RESTRITA");assertThat(jdbc.queryForObject("SELECT count(*) FROM sessoes WHERE revogado_em IS NULL",Long.class)).isZero();
        assertThatThrownBy(this::login).isInstanceOf(CredenciaisInvalidasException.class);
    }
    @Test void shouldSerializeRefreshAndQuarantineWithoutRestoringAccess() throws Exception {
        var first=login();var payload=EventosTeste.evento(UUID.randomUUID(),pessoa,"GERENTE",email,"ATIVO");
        var results=disputar(()->tentarRenovar(first.refreshToken()),()->{quarentena.registrar(new org.apache.kafka.clients.consumer.ConsumerRecord<>(br.com.portalcolaborador.identidade.quarentena.QuarentenaStore.TOPIC,0,0,pessoa.toString(),payload),"PERSISTENCIA_FALHOU");return "QUARENTENA";});
        assertThat(results).contains("QUARENTENA");assertThatThrownBy(()->fluxo.validar(pessoa,first.sessaoId())).isInstanceOf(CredenciaisInvalidasException.class);
        assertThat(jdbc.queryForObject("SELECT count(*) FROM refresh_tokens WHERE revogado_em IS NULL",Long.class)).isZero();
    }
    @Test void shouldObserveCredentialChangedWhileCreationWaitsOnIndependentDatabaseTransaction() throws Exception {
        var proof=autenticacao.autenticar(email,senha());var changed=senhas.codificar("Outra frase segura de teste 94!".toCharArray());var pool=java.util.concurrent.Executors.newSingleThreadExecutor();
        try(var owner=dataSource.getConnection()) {
            owner.setAutoCommit(false);try(var statement=owner.prepareStatement("SELECT conta_id FROM credenciais WHERE conta_id=? FOR UPDATE")){statement.setObject(1,conta);try(var rows=statement.executeQuery()){assertThat(rows.next()).isTrue();}}
            var future=pool.submit(()->transacao.criar(proof));
            org.awaitility.Awaitility.await().atMost(Duration.ofSeconds(8)).until(()->jdbc.queryForObject("SELECT count(*) FROM pg_stat_activity WHERE wait_event_type='Lock' AND query LIKE 'SELECT versao FROM credenciais%'",Long.class)==1);
            try(var statement=owner.prepareStatement("UPDATE credenciais SET senha_hash=? WHERE conta_id=?")){statement.setString(1,changed);statement.setObject(2,conta);assertThat(statement.executeUpdate()).isEqualTo(1);}
            owner.commit();assertThatThrownBy(()->future.get(20,java.util.concurrent.TimeUnit.SECONDS)).hasCauseInstanceOf(CredenciaisInvalidasException.class);
        } finally {pool.shutdownNow();assertThat(pool.awaitTermination(15,java.util.concurrent.TimeUnit.SECONDS)).isTrue();}
        assertThat(total("sessoes")).isZero();assertThat(total("refresh_tokens")).isZero();
    }
    @Test void shouldFailClosedOnActualDatabaseFailureWithoutConfirmingRevocation() {
        var first=login();jdbc.execute("ALTER TABLE sessoes RENAME TO sessoes_indisponiveis");
        try {
            assertThatThrownBy(()->fluxo.validar(pessoa,first.sessaoId())).isInstanceOf(AutenticacaoIndisponivelException.class).hasNoCause();
            assertThatThrownBy(()->fluxo.revogar(conta,first.sessaoId(),MotivoRevogacao.LOGOUT)).isInstanceOf(AutenticacaoIndisponivelException.class).hasNoCause();
        } finally {jdbc.execute("ALTER TABLE sessoes_indisponiveis RENAME TO sessoes");}
        assertThat(fluxo.validar(pessoa,first.sessaoId()).sessaoId()).isEqualTo(first.sessaoId());
    }

    @Test void shouldMigrateV12PreservingLegacyHistoryWithoutAuthorizingOldSessions() throws Exception {
        var url=postgres.getJdbcUrl().replace("/sessoes_seguranca","/sessoes_legadas");
        try(var connection=dataSource.getConnection();var statement=connection.createStatement()){statement.execute("CREATE DATABASE sessoes_legadas");}
        var sid=UUID.randomUUID();
        try {
            org.flywaydb.core.Flyway.configure().dataSource(url,postgres.getUsername(),postgres.getPassword()).target("12").load().migrate();
            try(var connection=java.sql.DriverManager.getConnection(url,postgres.getUsername(),postgres.getPassword())) {
                connection.setAutoCommit(false);
                try(var statement=connection.prepareStatement("INSERT INTO protecoes_pessoa(pessoa_id) VALUES (?)")){statement.setObject(1,pessoa);statement.executeUpdate();}
                try(var statement=connection.prepareStatement("INSERT INTO contas(id,pessoa_id,email_corporativo,papel,situacao_cadastral,estado_ativacao,versao_observada,versao,criado_em,alterado_em) VALUES (?,?,'legacy@empresa.example.com','GERENTE','ATIVO','ATIVA',1,0,CURRENT_TIMESTAMP,CURRENT_TIMESTAMP)")){statement.setObject(1,conta);statement.setObject(2,pessoa);statement.executeUpdate();}
                try(var statement=connection.prepareStatement("INSERT INTO credenciais(conta_id,senha_hash,criada_em) VALUES (?,?,CURRENT_TIMESTAMP)")){statement.setObject(1,conta);statement.setString(2,hash);statement.executeUpdate();}
                try(var statement=connection.prepareStatement("INSERT INTO sessoes(id,conta_id,criado_em,renovado_em,expira_inatividade_em,expira_absoluta_em) VALUES (?,?,CURRENT_TIMESTAMP,CURRENT_TIMESTAMP,CURRENT_TIMESTAMP+interval '7 days',CURRENT_TIMESTAMP+interval '30 days')")){statement.setObject(1,sid);statement.setObject(2,conta);statement.executeUpdate();}
                for(var value:List.of("a".repeat(64),"b".repeat(64))) {
                    try(var statement=connection.prepareStatement("INSERT INTO refresh_tokens(id,sessao_id,token_hash,emitido_em,expira_em) VALUES (?,?,?,CURRENT_TIMESTAMP,CURRENT_TIMESTAMP+interval '7 days')")){statement.setObject(1,UUID.randomUUID());statement.setObject(2,sid);statement.setString(3,value);statement.executeUpdate();}
                }
                connection.commit();
            }
            org.flywaydb.core.Flyway.configure().dataSource(url,postgres.getUsername(),postgres.getPassword()).target("13").load().migrate();
            try(var connection=java.sql.DriverManager.getConnection(url,postgres.getUsername(),postgres.getPassword());var statement=connection.prepareStatement("SELECT (SELECT count(*) FROM sessoes WHERE id=? AND revogado_em IS NOT NULL AND motivo_revogacao='LEGADO_SEM_REVALIDACAO' AND versao_credencial IS NULL)=1 AND (SELECT count(*) FROM refresh_tokens WHERE revogado_em IS NOT NULL)=2 AND (SELECT count(*) FROM contas)=1 AND (SELECT senha_hash=? FROM credenciais WHERE conta_id=?)")) {
                statement.setObject(1,sid);statement.setString(2,hash);statement.setObject(3,conta);try(var rows=statement.executeQuery()){assertThat(rows.next()).isTrue();assertThat(rows.getBoolean(1)).isTrue();}
            }
        } finally {try(var connection=dataSource.getConnection();var statement=connection.createStatement()){statement.execute("DROP DATABASE sessoes_legadas");}}
    }

}
