package br.com.portalcolaborador.identidade;
import java.time.Duration;
import java.util.*;
import java.net.URI;
import java.net.http.*;
import org.junit.jupiter.api.*;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.beans.factory.annotation.*;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.system.*;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.testcontainers.junit.jupiter.*;
import org.testcontainers.postgresql.PostgreSQLContainer;
import org.testcontainers.containers.GenericContainer;
import br.com.portalcolaborador.identidade.convite.*;
import br.com.portalcolaborador.identidade.provisionamento.ProvisionamentoContas;
import static org.assertj.core.api.Assertions.*;
@SpringBootTest @ActiveProfiles("test") @Testcontainers @ExtendWith(OutputCaptureExtension.class)
class ConvitesIT {
    @Container @ServiceConnection static final PostgreSQLContainer postgres=new PostgreSQLContainer("postgres:18.7")
        .withDatabaseName("identidade_db").withUsername("identidade_user").withPassword(UUID.randomUUID().toString());
    @Autowired org.springframework.transaction.PlatformTransactionManager transactionManager;
    @Autowired br.com.portalcolaborador.identidade.conta.ProtecaoPessoa protecao;
    @Autowired br.com.portalcolaborador.identidade.quarentena.QuarentenaStore store;
    @Autowired io.micrometer.core.instrument.MeterRegistry registry;
    @Autowired JdbcTemplate jdbc;@Autowired ProvisionamentoContas provisionamento;
    @Autowired CriptografiaConvites crypto;
    @Autowired AtivacaoContas ativacao;@Autowired Senhas senhas;
    @Autowired EnvioConvites envio;@Autowired FilaConvites fila;@Autowired EmissorConvites emissor;
    @Autowired @Qualifier("mailpitTeste") GenericContainer<?> mailpit;
    private final HttpClient http=HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(3)).build();
    private final tools.jackson.databind.json.JsonMapper json=new tools.jackson.databind.json.JsonMapper();
    @AfterEach void limpar(CapturedOutput logs) {
        try { jdbc.update("DELETE FROM ocorrencias_kafka");jdbc.update("DELETE FROM quarentenas_pessoa");jdbc.update("DELETE FROM eventos_inbox");jdbc.update("DELETE FROM contas");jdbc.update("DELETE FROM restricoes_pessoa");jdbc.update("DELETE FROM protecoes_pessoa");jdbc.update("DELETE FROM auditoria_ativacao");
        } finally { http.close(); }assertThat(logs.getAll().contains("#token=")).isFalse();
    }
    private UUID cadastrar() {
        var pessoa=UUID.randomUUID();provisionamento.processar(EventosTeste.evento(UUID.randomUUID(),pessoa,"GERENTE",pessoa+"@empresa.example.com","ATIVO"));
        return jdbc.queryForObject("SELECT id FROM contas WHERE pessoa_id=?",UUID.class,pessoa);
    }
    private tools.jackson.databind.JsonNode api(String path) throws Exception {
        var request=HttpRequest.newBuilder(URI.create("http://"+mailpit.getHost()+":"+mailpit.getMappedPort(8025)+"/api/v1/"+path)).timeout(Duration.ofSeconds(5)).build();
        var response=http.send(request,HttpResponse.BodyHandlers.ofString());assertThat(response.statusCode()).isEqualTo(200);return json.readTree(response.body());
    }
    private List<String> mensagens(UUID conta) throws Exception {
        var email=jdbc.queryForObject("SELECT email_corporativo FROM contas WHERE id=?",String.class,conta);var ids=new ArrayList<String>();
        for(var message:api("messages").path("messages")) {
            for(var to:message.path("To")) { if(email.equals(to.path("Address").asString())) { ids.add(message.path("ID").asString()); } }
        }
        return ids;
    }
    private String token(UUID conta) throws Exception {
        var ids=mensagens(conta);assertThat(ids.size()).isGreaterThan(0);String text=api("message/"+ids.getFirst()).path("Text").asString();
        assertThat(text.contains("24 horas")).isTrue();assertThat(text.contains("http://127.0.0.1:4200/ativacao#token=")).isTrue();
        var matcher=java.util.regex.Pattern.compile("#token=([A-Za-z0-9_-]{43})").matcher(text);assertThat(matcher.find()).isTrue();return matcher.group(1);
    }
    @Test void shouldSendRealSmtpAndEraseEncryptedMaterial(CapturedOutput logs) throws Exception {
        var conta=cadastrar();envio.executar();String token=token(conta);
        assertThat(jdbc.queryForObject("SELECT token_hash FROM tokens_ativacao WHERE conta_id=?",String.class,conta).equals(new Tokens().hash(token))).isTrue();
        assertThat(jdbc.queryForObject("SELECT estado FROM notificacoes_convite WHERE conta_id=?",String.class,conta)).isEqualTo("ENVIADO");
        assertThat(jdbc.queryForObject("SELECT cifra IS NULL AND nonce IS NULL FROM notificacoes_convite WHERE conta_id=?",Boolean.class,conta)).isTrue();
        assertThat(logs.getAll().contains(token)).isFalse();
    }
    @Test void shouldRetryRealSmtpFailureWithoutGeneratingAnotherToken() throws Exception {
        var conta=cadastrar();mailpit.getDockerClient().pauseContainerCmd(mailpit.getContainerId()).exec();
        try { envio.executar(); } finally { mailpit.getDockerClient().unpauseContainerCmd(mailpit.getContainerId()).exec(); }
        assertThat(jdbc.queryForObject("SELECT estado FROM notificacoes_convite WHERE conta_id=?",String.class,conta)).isEqualTo("PENDENTE");
        assertThat(jdbc.queryForObject("SELECT tentativas FROM notificacoes_convite WHERE conta_id=?",Integer.class,conta)).isEqualTo(1);
        assertThat(jdbc.queryForObject("SELECT count(*) FROM tokens_ativacao WHERE conta_id=?",Long.class,conta)).isEqualTo(1);
        jdbc.update("UPDATE notificacoes_convite SET proxima_em=CURRENT_TIMESTAMP WHERE conta_id=?",conta);envio.executar();assertThat(token(conta).length()).isEqualTo(43);
    }
    @Test void shouldRetainSameInvitationAfterSmtpAckBeforeDatabaseFailure() throws Exception {
        var conta=cadastrar();jdbc.execute("ALTER TABLE notificacoes_convite ADD CONSTRAINT ck_it_confirmacao CHECK(estado<>'ENVIADO')");
        try { envio.executar(); } finally { jdbc.execute("ALTER TABLE notificacoes_convite DROP CONSTRAINT ck_it_confirmacao"); }
        assertThat(jdbc.queryForObject("SELECT estado FROM notificacoes_convite WHERE conta_id=?",String.class,conta)).isEqualTo("PENDENTE");String first=token(conta);
        jdbc.update("UPDATE notificacoes_convite SET proxima_em=CURRENT_TIMESTAMP WHERE conta_id=?",conta);envio.executar();
        assertThat(mensagens(conta).size()).isEqualTo(2);assertThat(token(conta).equals(first)).isTrue();
    }
    @Test void shouldFenceExpiredWorkerAndRecoverLease() throws Exception {
        var conta=cadastrar();var first=fila.adquirir().orElseThrow();
        jdbc.update("UPDATE notificacoes_convite SET lease_ate=CURRENT_TIMESTAMP-interval '1 second' WHERE id=?",first.id());
        var second=fila.adquirir().orElseThrow();assertThat(first.token().equals(second.token())).isFalse();
        assertThatThrownBy(()->fila.confirmar(first)).hasMessage("LEASE_NOTIFICACAO_PERDIDO");envio.enviar(second);
        assertThat(mensagens(conta).size()).isEqualTo(1);
    }
    @Test void shouldExpireBeforeSendingAndEraseMaterial() throws Exception {
        var conta=cadastrar();jdbc.update("UPDATE tokens_ativacao SET criado_em=CURRENT_TIMESTAMP-interval '48 hours',expira_em=CURRENT_TIMESTAMP-interval '1 hour' WHERE conta_id=?",conta);
        envio.executar();assertThat(mensagens(conta).size()).isZero();
        assertThat(jdbc.queryForObject("SELECT estado FROM tokens_ativacao WHERE conta_id=?",String.class,conta)).isEqualTo("EXPIRADO");
        assertThat(jdbc.queryForObject("SELECT cifra IS NULL FROM notificacoes_convite WHERE conta_id=?",Boolean.class,conta)).isTrue();
    }
    @Test void shouldRejectTamperingAsPermanentAndNotSend() throws Exception {
        var conta=cadastrar();jdbc.update("UPDATE notificacoes_convite SET cifra=decode(repeat('00',59),'hex') WHERE conta_id=?",conta);envio.executar();
        assertThat(mensagens(conta).size()).isZero();assertThat(jdbc.queryForObject("SELECT estado FROM notificacoes_convite WHERE conta_id=?",String.class,conta)).isEqualTo("FALHA");
        assertThat(jdbc.queryForObject("SELECT cifra IS NULL FROM notificacoes_convite WHERE conta_id=?",Boolean.class,conta)).isTrue();
    }
    @Test void shouldAtomicallyActivateUsingTokenReceivedBySmtp() throws Exception {
        var conta=cadastrar();envio.executar();String token=token(conta);char[] password="Minha frase segura de ativação".toCharArray();ativacao.ativar(token,password);
        assertThat(jdbc.queryForObject("SELECT estado_ativacao FROM contas WHERE id=?",String.class,conta)).isEqualTo("ATIVA");
        assertThat(jdbc.queryForObject("SELECT papel='GERENTE' AND situacao_cadastral='ATIVO' AND versao_observada=1 AND versao_seguranca_efetivada=0 FROM contas WHERE id=?",Boolean.class,conta)).isTrue();
        var hash=jdbc.queryForObject("SELECT senha_hash FROM credenciais WHERE conta_id=?",String.class,conta);assertThat(senhas.conferir(password,hash)).isTrue();
        assertThat(jdbc.queryForObject("SELECT estado FROM tokens_ativacao WHERE conta_id=?",String.class,conta)).isEqualTo("CONSUMIDO");
        assertThat(jdbc.queryForObject("SELECT count(*) FROM auditoria_ativacao WHERE conta_id=? AND operacao='ATIVACAO' AND resultado='CONCLUIDA'",Long.class,conta)).isEqualTo(1);
        assertThatThrownBy(()->ativacao.ativar(token,password)).isInstanceOf(ConviteInvalidoException.class);
    }
    @Test void shouldRollbackActivationIfCredentialPersistenceFails() throws Exception {
        var conta=cadastrar();envio.executar();String token=token(conta);
        jdbc.execute("ALTER TABLE credenciais ADD CONSTRAINT ck_it_credencial CHECK(false)");
        try { assertThatThrownBy(()->ativacao.ativar(token,"Outra frase longa de teste".toCharArray())).isInstanceOf(org.springframework.dao.DataIntegrityViolationException.class); }
        finally { jdbc.execute("ALTER TABLE credenciais DROP CONSTRAINT ck_it_credencial"); }
        assertThat(jdbc.queryForObject("SELECT estado_ativacao FROM contas WHERE id=?",String.class,conta)).isEqualTo("PENDENTE_ATIVACAO");
        assertThat(jdbc.queryForObject("SELECT estado FROM tokens_ativacao WHERE conta_id=?",String.class,conta)).isEqualTo("ATIVO");
        assertThat(jdbc.queryForObject("SELECT count(*) FROM credenciais WHERE conta_id=?",Long.class,conta)).isZero();
        ativacao.ativar(token,"Outra frase longa de teste".toCharArray());assertThat(jdbc.queryForObject("SELECT count(*) FROM credenciais WHERE conta_id=?",Long.class,conta)).isEqualTo(1);
    }
    @Test void shouldRejectExpiredRevokedOrInelegibleTokens() throws Exception {
        var conta=cadastrar();envio.executar();String token=token(conta);
        jdbc.update("UPDATE tokens_ativacao SET criado_em=CURRENT_TIMESTAMP-interval '48 hours',expira_em=CURRENT_TIMESTAMP-interval '1 hour' WHERE conta_id=?",conta);
        assertThatThrownBy(()->ativacao.ativar(token,"Outra frase longa de teste".toCharArray())).isInstanceOf(ConviteInvalidoException.class);
        emissor.reenviar(jdbc.queryForObject("SELECT email_corporativo FROM contas WHERE id=?",String.class,conta));
        assertThatThrownBy(()->ativacao.ativar(token,"Outra frase longa de teste".toCharArray())).isInstanceOf(ConviteInvalidoException.class);
        envio.executar();String fresh=token(conta);jdbc.update("UPDATE contas SET situacao_cadastral='INATIVO' WHERE id=?",conta);
        assertThatThrownBy(()->ativacao.ativar(fresh,"Outra frase longa de teste".toCharArray())).isInstanceOf(ConviteInvalidoException.class);
        assertThat(jdbc.queryForObject("SELECT count(*) FROM credenciais WHERE conta_id=?",Long.class,conta)).isZero();
    }

    private List<Boolean> disputar(java.util.concurrent.Callable<Boolean> first,java.util.concurrent.Callable<Boolean> second) throws Exception {
        var ready=new java.util.concurrent.CountDownLatch(2);var start=new java.util.concurrent.CountDownLatch(1);var pool=java.util.concurrent.Executors.newFixedThreadPool(2);
        try {
            var results=new ArrayList<java.util.concurrent.Future<Boolean>>();
            for(var task:List.of(first,second)) { results.add(pool.submit(()->{ready.countDown();if(!start.await(10,java.util.concurrent.TimeUnit.SECONDS)) { throw new IllegalStateException("BARREIRA_EXPIRADA"); }return task.call();})); }
            assertThat(ready.await(10,java.util.concurrent.TimeUnit.SECONDS)).isTrue();start.countDown();
            return List.of(results.get(0).get(20,java.util.concurrent.TimeUnit.SECONDS),results.get(1).get(20,java.util.concurrent.TimeUnit.SECONDS));
        } finally { start.countDown();pool.shutdownNow();assertThat(pool.awaitTermination(10,java.util.concurrent.TimeUnit.SECONDS)).isTrue(); }
    }
    private boolean ativarConcorrente(String token) {
        try { ativacao.ativar(token,"Frase longa para concorrência".toCharArray());return true; }
        catch(ConviteInvalidoException expected) { return false; }
    }
    @Test void shouldConsumeTokenExactlyOnceUnderRealConcurrency() throws Exception {
        var conta=cadastrar();envio.executar();String token=token(conta);var results=disputar(()->ativarConcorrente(token),()->ativarConcorrente(token));
        assertThat(results).containsExactlyInAnyOrder(true,false);
        assertThat(jdbc.queryForObject("SELECT count(*) FROM credenciais WHERE conta_id=?",Long.class,conta)).isEqualTo(1);
        assertThat(jdbc.queryForObject("SELECT count(*) FROM auditoria_ativacao WHERE conta_id=? AND operacao='ATIVACAO' AND resultado='CONCLUIDA'",Long.class,conta)).isEqualTo(1);
    }
    @Test void shouldSerializeConcurrentReissuesAndCancelOldMaterial() throws Exception {
        var conta=cadastrar();String email=jdbc.queryForObject("SELECT email_corporativo FROM contas WHERE id=?",String.class,conta);
        assertThat(disputar(()->{emissor.reenviar(email);return true;},()->{emissor.reenviar("  "+email.toUpperCase(Locale.ROOT)+"  ");return true;})).containsOnly(true);
        assertThat(jdbc.queryForObject("SELECT count(*) FROM tokens_ativacao WHERE conta_id=? AND estado='ATIVO'",Long.class,conta)).isEqualTo(1);
        assertThat(jdbc.queryForObject("SELECT count(*) FROM notificacoes_convite WHERE conta_id=? AND estado='CANCELADO' AND cifra IS NULL",Long.class,conta)).isEqualTo(2);
        envio.executar();assertThat(mensagens(conta).size()).isEqualTo(1);
    }
    @Test void shouldKeepConsistentStateWhenActivationRacesReissue() throws Exception {
        var conta=cadastrar();envio.executar();String token=token(conta);String email=jdbc.queryForObject("SELECT email_corporativo FROM contas WHERE id=?",String.class,conta);
        var results=disputar(()->ativarConcorrente(token),()->{emissor.reenviar(email);return true;});
        boolean activated=results.getFirst();
        assertThat(jdbc.queryForObject("SELECT count(*) FROM credenciais WHERE conta_id=?",Long.class,conta)).isEqualTo(activated?1:0);
        assertThat(jdbc.queryForObject("SELECT count(*) FROM tokens_ativacao WHERE conta_id=? AND estado='ATIVO'",Long.class,conta)).isEqualTo(activated?0:1);
    }
    @Test void shouldRejectActivationAfterIndependentRestrictionOrOpenQuarantine() throws Exception {
        var conta=cadastrar();envio.executar();String token=token(conta);var pessoa=jdbc.queryForObject("SELECT pessoa_id FROM contas WHERE id=?",UUID.class,conta);
        var tx=new org.springframework.transaction.support.TransactionTemplate(transactionManager);
        var ready=new java.util.concurrent.CountDownLatch(1);var release=new java.util.concurrent.CountDownLatch(1);var pool=java.util.concurrent.Executors.newFixedThreadPool(2);
        try {
            var fence=pool.submit(()->tx.executeWithoutResult(status->{protecao.restringir(pessoa,UUID.randomUUID(),br.com.portalcolaborador.identidade.conta.TipoRestricao.SEGURANCA,9);ready.countDown();try { if(!release.await(10,java.util.concurrent.TimeUnit.SECONDS)) { throw new IllegalStateException("BARREIRA_EXPIRADA"); } }catch(InterruptedException ex){Thread.currentThread().interrupt();throw new IllegalStateException("INTERROMPIDO");}}));
            assertThat(ready.await(10,java.util.concurrent.TimeUnit.SECONDS)).isTrue();var activation=pool.submit(()->ativarConcorrente(token));
            org.awaitility.Awaitility.await().atMost(Duration.ofSeconds(10)).untilAsserted(()->assertThat(jdbc.queryForObject("SELECT EXISTS(SELECT 1 FROM pg_stat_activity WHERE wait_event_type='Lock' AND query LIKE 'SELECT pessoa_id FROM protecoes_pessoa%')",Boolean.class)).isTrue());
            release.countDown();fence.get(15,java.util.concurrent.TimeUnit.SECONDS);
            assertThat(activation.get(15,java.util.concurrent.TimeUnit.SECONDS)).isFalse();
        } finally {release.countDown();pool.shutdownNow();assertThat(pool.awaitTermination(10,java.util.concurrent.TimeUnit.SECONDS)).isTrue();}
        assertThat(jdbc.queryForObject("SELECT count(*) FROM credenciais WHERE conta_id=?",Long.class,conta)).isZero();
        assertThat(jdbc.queryForObject("SELECT versao_fence FROM restricoes_pessoa WHERE pessoa_id=?",Long.class,pessoa)).isEqualTo(9);
        jdbc.update("DELETE FROM restricoes_pessoa WHERE pessoa_id=?",pessoa);
        store.registrar(new org.apache.kafka.clients.consumer.ConsumerRecord<>(br.com.portalcolaborador.identidade.quarentena.QuarentenaStore.TOPIC,0,0,pessoa.toString(),EventosTeste.evento(UUID.randomUUID(),pessoa,"GERENTE","quarantine@empresa.example.com","ATIVO")),"CONTRATO_INVALIDO");
        assertThatThrownBy(()->ativacao.ativar(token,"Frase longa para concorrência".toCharArray())).isInstanceOf(ConviteInvalidoException.class);
    }
    @Test void shouldBoundRetriesAndEraseTerminalMaterial() {
        var conta=cadastrar();mailpit.getDockerClient().pauseContainerCmd(mailpit.getContainerId()).exec();
        try { for(int n=0;n<4;n++) {jdbc.update("UPDATE notificacoes_convite SET proxima_em=CURRENT_TIMESTAMP WHERE conta_id=?",conta);envio.executar();} }
        finally {mailpit.getDockerClient().unpauseContainerCmd(mailpit.getContainerId()).exec();}
        assertThat(jdbc.queryForObject("SELECT tentativas FROM notificacoes_convite WHERE conta_id=?",Integer.class,conta)).isEqualTo(4);
        assertThat(jdbc.queryForObject("SELECT estado FROM notificacoes_convite WHERE conta_id=?",String.class,conta)).isEqualTo("FALHA");
        assertThat(jdbc.queryForObject("SELECT cifra IS NULL FROM notificacoes_convite WHERE conta_id=?",Boolean.class,conta)).isTrue();
        assertThat(fila.adquirir()).isEmpty();
    }
    @Test void shouldReturnGenericReissueForMissingActiveInactiveAndRestrictedAccounts() throws Exception {
        assertThatCode(()->emissor.reenviar("missing@empresa.example.com")).doesNotThrowAnyException();
        var conta=cadastrar();envio.executar();String token=token(conta);ativacao.ativar(token,"Frase longa para concorrência".toCharArray());
        String email=jdbc.queryForObject("SELECT email_corporativo FROM contas WHERE id=?",String.class,conta);emissor.reenviar(email);
        assertThat(jdbc.queryForObject("SELECT count(*) FROM tokens_ativacao WHERE conta_id=?",Long.class,conta)).isEqualTo(1);
        jdbc.update("UPDATE contas SET situacao_cadastral='INATIVO' WHERE id=?",conta);assertThatCode(()->emissor.reenviar(email)).doesNotThrowAnyException();
    }

    @Test void shouldRollbackCredentialTokenAndAccountIfAuditFails() throws Exception {
        var conta=cadastrar();envio.executar();String token=token(conta);double before=registry.get("portal.ativacoes.concluidas").counter().count();
        jdbc.execute("ALTER TABLE auditoria_ativacao ADD CONSTRAINT ck_it_auditoria CHECK(operacao<>'ATIVACAO')");
        try { assertThatThrownBy(()->ativacao.ativar(token,"Uma frase segura para auditar".toCharArray())).isInstanceOf(org.springframework.dao.DataIntegrityViolationException.class); }
        finally { jdbc.execute("ALTER TABLE auditoria_ativacao DROP CONSTRAINT ck_it_auditoria"); }
        assertThat(jdbc.queryForObject("SELECT count(*) FROM credenciais WHERE conta_id=?",Long.class,conta)).isZero();
        assertThat(jdbc.queryForObject("SELECT estado_ativacao FROM contas WHERE id=?",String.class,conta)).isEqualTo("PENDENTE_ATIVACAO");
        assertThat(jdbc.queryForObject("SELECT estado FROM tokens_ativacao WHERE conta_id=?",String.class,conta)).isEqualTo("ATIVO");
        assertThat(registry.get("portal.ativacoes.concluidas").counter().count()).isEqualTo(before);
    }
    @Test void shouldCancelRecipientMismatchAndKeepMetricsFreeOfPersonalTags() throws Exception {
        var conta=cadastrar();jdbc.update("UPDATE contas SET email_corporativo='changed@empresa.example.com' WHERE id=?",conta);envio.executar();
        assertThat(mensagens(conta).size()).isZero();assertThat(jdbc.queryForObject("SELECT estado FROM notificacoes_convite WHERE conta_id=?",String.class,conta)).isEqualTo("CANCELADO");
        for(var meter:registry.getMeters()) { if(meter.getId().getName().startsWith("portal.notificacoes") || meter.getId().getName().startsWith("portal.convites") || meter.getId().getName().startsWith("portal.ativacoes")) { for(var tag:meter.getId().getTags()) { assertThat(tag.getKey()).isEqualTo("error");assertThat(tag.getValue()).isEqualTo("none"); } } }
    }

    @Test void shouldRejectSmtpInsideAnExistingTransaction() {
        var conta=cadastrar();var tx=new org.springframework.transaction.support.TransactionTemplate(transactionManager);
        assertThatThrownBy(()->tx.executeWithoutResult(status->envio.executar())).hasMessage("SMTP_FORA_DA_TRANSACAO");
        assertThat(jdbc.queryForObject("SELECT tentativas FROM notificacoes_convite WHERE conta_id=?",Integer.class,conta)).isZero();
    }

    @Test void shouldSerializeActivationAgainstConcurrentQuarantine() throws Exception {
        var conta=cadastrar();envio.executar();String token=token(conta);var pessoa=jdbc.queryForObject("SELECT pessoa_id FROM contas WHERE id=?",UUID.class,conta);
        var tx=new org.springframework.transaction.support.TransactionTemplate(transactionManager);var ready=new java.util.concurrent.CountDownLatch(1);var release=new java.util.concurrent.CountDownLatch(1);var pool=java.util.concurrent.Executors.newFixedThreadPool(2);
        try {
            var quarantine=pool.submit(()->tx.executeWithoutResult(status->{
                store.registrar(new org.apache.kafka.clients.consumer.ConsumerRecord<>(br.com.portalcolaborador.identidade.quarentena.QuarentenaStore.TOPIC,0,99,pessoa.toString(),EventosTeste.evento(UUID.randomUUID(),pessoa,"GERENTE","quarantine-race@empresa.example.com","ATIVO")),"CONTRATO_INVALIDO");ready.countDown();
                try {if(!release.await(15,java.util.concurrent.TimeUnit.SECONDS)) {throw new IllegalStateException("BARREIRA_EXPIRADA");}}catch(InterruptedException ex){Thread.currentThread().interrupt();throw new IllegalStateException("INTERROMPIDO");}
            }));
            assertThat(ready.await(10,java.util.concurrent.TimeUnit.SECONDS)).isTrue();var activation=pool.submit(()->ativarConcorrente(token));
            org.awaitility.Awaitility.await().atMost(Duration.ofSeconds(10)).untilAsserted(()->assertThat(jdbc.queryForObject("SELECT EXISTS(SELECT 1 FROM pg_stat_activity WHERE wait_event_type='Lock' AND query LIKE 'SELECT pessoa_id FROM protecoes_pessoa%')",Boolean.class)).isTrue());
            release.countDown();quarantine.get(15,java.util.concurrent.TimeUnit.SECONDS);assertThat(activation.get(15,java.util.concurrent.TimeUnit.SECONDS)).isFalse();
        } finally {release.countDown();pool.shutdownNow();assertThat(pool.awaitTermination(10,java.util.concurrent.TimeUnit.SECONDS)).isTrue();}
        assertThat(jdbc.queryForObject("SELECT count(*) FROM credenciais WHERE conta_id=?",Long.class,conta)).isZero();
    }
    @Test void shouldCancelUnsentMaterialOnConsumptionAndRejectOldLease() {
        var conta=cadastrar();var lease=fila.adquirir().orElseThrow();
        var token=jdbc.queryForObject("SELECT * FROM notificacoes_convite WHERE conta_id=?",(rs,row)->crypto.decifrar(new CriptografiaConvites.Material(rs.getBytes("cifra"),rs.getBytes("nonce"),rs.getString("versao_chave")),rs.getObject("id",UUID.class),conta,rs.getObject("token_id",UUID.class)),conta);
        ativacao.ativar(token,"Minha frase válida antes de enviar".toCharArray());envio.enviar(lease);
        assertThat(jdbc.queryForObject("SELECT estado='CANCELADO' AND cifra IS NULL AND nonce IS NULL FROM notificacoes_convite WHERE conta_id=?",Boolean.class,conta)).isTrue();
        assertThatThrownBy(()->fila.confirmar(lease)).hasMessage("LEASE_NOTIFICACAO_PERDIDO");
    }

    @Test void shouldAuditGenericInvalidTokensWithoutPersistingTheirContent() {
        var token=new Tokens().gerar().valor();
        assertThatThrownBy(()->ativacao.ativar(token,"Outra frase longa de teste".toCharArray())).isInstanceOf(ConviteInvalidoException.class);
        assertThat(jdbc.queryForObject("SELECT count(*) FROM auditoria_ativacao WHERE resultado='REJEITADA' AND conta_id IS NULL AND codigo='TOKEN_INVALIDO'",Long.class)).isEqualTo(1);
        assertThat(jdbc.queryForObject("SELECT count(*) FROM credenciais",Long.class)).isZero();
    }

}
