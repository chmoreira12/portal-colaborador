package br.com.portalcolaborador.identidade.jwt;
import br.com.portalcolaborador.security.common.VerificacaoUsuarioIndisponivelException;
import br.com.portalcolaborador.security.common.SessaoUsuarioInvalidaException;
import br.com.portalcolaborador.security.common.AutenticacaoJwtUsuario;
import java.time.*;
import java.util.*;
import java.util.concurrent.*;
import org.junit.jupiter.api.*;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.system.*;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.server.resource.InvalidBearerTokenException;
import org.springframework.security.oauth2.server.resource.authentication.BearerTokenAuthenticationToken;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;
import org.testcontainers.junit.jupiter.*;
import org.testcontainers.postgresql.PostgreSQLContainer;
import br.com.portalcolaborador.identidade.conta.*;
import br.com.portalcolaborador.identidade.convite.Senhas;
import br.com.portalcolaborador.identidade.sessao.*;
import static org.assertj.core.api.Assertions.*;
@SpringBootTest @ActiveProfiles("test") @Import(ConfiguracaoTesteSessoes.class) @Testcontainers @ExtendWith(OutputCaptureExtension.class)
class AutenticacaoSessaoUsuarioIT {
 @Container @ServiceConnection static final PostgreSQLContainer postgres=new PostgreSQLContainer("postgres:18.7").withDatabaseName("auth_sessao").withUsername("teste").withPassword(UUID.randomUUID().toString());
 @Autowired AutenticacaoJwtUsuario auth;@Autowired FluxoSessoes sessoes;@Autowired ProtecaoPessoa protecao;@Autowired ContaRepository contas;@Autowired Senhas senhas;
 @Autowired JdbcTemplate jdbc;@Autowired PlatformTransactionManager transactions;@Autowired ConfiguracaoTesteSessoes.RelogioTeste clock;@Autowired EmissorAccessToken emissor;
 private UUID pessoa,conta;private EmissaoSessao session;private String email,hash;private final List<String> secrets=new ArrayList<>();
 @BeforeEach void setup(){clock.definir(Instant.parse("2026-12-14T12:00:00Z"));pessoa=UUID.randomUUID();email=pessoa+"@empresa.example.com";char[] senha=" Uma frase segura de autenticação 94! ".toCharArray();try{hash=senhas.codificar(senha);conta=new TransactionTemplate(transactions).execute(status->{protecao.bloquear(pessoa);var c=contas.saveAndFlush(new Conta(pessoa,email,Papel.GERENTE,SituacaoCadastral.ATIVO,1));jdbc.update("INSERT INTO credenciais(conta_id,senha_hash,criada_em) VALUES (?,?,?)",c.getId(),hash,java.sql.Timestamp.from(clock.instant()));jdbc.update("UPDATE contas SET estado_ativacao='ATIVA' WHERE id=?",c.getId());return c.getId();});session=sessoes.autenticar(email,senha);secrets.add(session.accessToken());secrets.add(session.refreshToken());}finally{Arrays.fill(senha,'\0');}}
 @AfterEach void cleanup(CapturedOutput logs){try{assertThat(logs.getAll().contains(email)).isFalse();assertThat(logs.getAll().contains(hash)).isFalse();for(String value:secrets){assertThat(logs.getAll().contains(value)).isFalse();}assertThat(SecurityContextHolder.getContext().getAuthentication()).isNull();}finally{jdbc.update("DELETE FROM auditoria_sessoes");jdbc.update("DELETE FROM refresh_tokens");jdbc.update("DELETE FROM sessoes");jdbc.update("DELETE FROM quarentenas_pessoa");jdbc.update("DELETE FROM contas");jdbc.update("DELETE FROM restricoes_pessoa");jdbc.update("DELETE FROM protecoes_pessoa");SecurityContextHolder.clearContext();}}
 private org.springframework.security.core.Authentication authenticate(String token){return auth.authenticate(new BearerTokenAuthenticationToken(token));}
 private String signed(UUID p,UUID sid,Papel papel){var t=emissor.emitir(p,sid,papel,clock.instant().plusSeconds(3600),clock.instant().plusSeconds(86400));secrets.add(t.valor());return t.valor();}
 private void denied(String token){assertThatThrownBy(()->authenticate(token)).isInstanceOf(SessaoUsuarioInvalidaException.class).hasNoCause();}
 @Test void shouldAuthenticateWithoutCreatingOrRenewingSessionAndNeverCachePositiveResults(){
 var before=jdbc.queryForMap("SELECT renovado_em,expira_inatividade_em,expira_absoluta_em FROM sessoes WHERE id=?",session.sessaoId());long audits=jdbc.queryForObject("SELECT count(*) FROM auditoria_sessoes",Long.class);
 assertThat(authenticate(session.accessToken()).getName()).isEqualTo(pessoa.toString());assertThat(authenticate(session.accessToken()).getAuthorities()).extracting("authority").contains("ROLE_GERENTE");
 assertThat(jdbc.queryForMap("SELECT renovado_em,expira_inatividade_em,expira_absoluta_em FROM sessoes WHERE id=?",session.sessaoId())).isEqualTo(before);assertThat(jdbc.queryForObject("SELECT count(*) FROM sessoes",Long.class)).isEqualTo(1);assertThat(jdbc.queryForObject("SELECT count(*) FROM refresh_tokens",Long.class)).isEqualTo(1);assertThat(jdbc.queryForObject("SELECT count(*) FROM auditoria_sessoes",Long.class)).isEqualTo(audits);
 }
 @Test void shouldRejectMissingMismatchedAndCurrentlyIneligibleState(){
 denied(signed(pessoa,UUID.randomUUID(),Papel.GERENTE));denied(signed(UUID.randomUUID(),session.sessaoId(),Papel.GERENTE));denied(signed(pessoa,session.sessaoId(),Papel.COLABORADOR));
 jdbc.update("UPDATE contas SET situacao_cadastral='INATIVO' WHERE id=?",conta);denied(session.accessToken());jdbc.update("UPDATE contas SET situacao_cadastral='ATIVO' WHERE id=?",conta);
 UUID restriction=UUID.randomUUID();jdbc.update("INSERT INTO restricoes_pessoa(id,pessoa_id,tipo,versao_fence) VALUES (?,?,'SEGURANCA',1)",restriction,pessoa);denied(session.accessToken());jdbc.update("DELETE FROM restricoes_pessoa WHERE id=?",restriction);
 jdbc.update("INSERT INTO quarentenas_pessoa(pessoa_id,estado) VALUES (?,'RECUPERANDO')",pessoa);denied(session.accessToken());jdbc.update("DELETE FROM quarentenas_pessoa WHERE pessoa_id=?",pessoa);
 jdbc.update("UPDATE credenciais SET senha_hash=? WHERE conta_id=?",senhas.codificar(" Outra frase segura de teste 73! ".toCharArray()),conta);denied(session.accessToken());
 }
 @Test void shouldRejectAnExpiredSessionEvenWithFreshCryptographicallyValidToken(){clock.avancar(Duration.ofDays(8));denied(signed(pessoa,session.sessaoId(),Papel.GERENTE));}
 @Test void shouldObserveRevocationAfterCommitOnIndependentConnection()throws Exception{
 var begin=new CountDownLatch(1);var committed=new CountDownLatch(1);
 try(var executor=Executors.newSingleThreadExecutor()){
 var revoke=executor.submit(()->{if(!begin.await(3,TimeUnit.SECONDS)){throw new IllegalStateException("PRAZO_TESTE");}sessoes.revogar(conta,session.sessaoId(),MotivoRevogacao.LOGOUT);committed.countDown();return true;});
 try{assertThat(authenticate(session.accessToken()).isAuthenticated()).isTrue();}finally{begin.countDown();}
 assertThat(committed.await(5,TimeUnit.SECONDS)).isTrue();assertThat(revoke.get(1,TimeUnit.SECONDS)).isTrue();
 try(var connection=java.sql.DriverManager.getConnection(postgres.getJdbcUrl(),postgres.getUsername(),postgres.getPassword());var stmt=connection.prepareStatement("SELECT revogado_em IS NOT NULL FROM sessoes WHERE id=?")){stmt.setObject(1,session.sessaoId());try(var rows=stmt.executeQuery()){assertThat(rows.next()).isTrue();assertThat(rows.getBoolean(1)).isTrue();}}
 denied(session.accessToken());
 }}
 @Test void shouldDistinguishUnavailablePersistenceFromInvalidCredentials(){
 jdbc.execute("ALTER TABLE sessoes RENAME TO sessoes_offline");try{var failure=catchThrowable(()->authenticate(session.accessToken()));assertThat(failure).isInstanceOf(VerificacaoUsuarioIndisponivelException.class).hasNoCause();assertThat(((VerificacaoUsuarioIndisponivelException)failure).motivo()).isEqualTo(VerificacaoUsuarioIndisponivelException.Motivo.PERSISTENCIA);assertThatThrownBy(()->authenticate("invalid")).isInstanceOf(InvalidBearerTokenException.class);clock.avancar(Duration.ofMinutes(6));assertThatThrownBy(()->authenticate(session.accessToken())).isInstanceOf(InvalidBearerTokenException.class).isNotInstanceOf(VerificacaoUsuarioIndisponivelException.class);}finally{jdbc.execute("ALTER TABLE sessoes_offline RENAME TO sessoes");}
 }
}
