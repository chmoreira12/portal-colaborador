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
    @Autowired JdbcTemplate jdbc;@Autowired ProvisionamentoContas provisionamento;
    @Autowired AtivacaoContas ativacao;@Autowired Senhas senhas;
    @Autowired EnvioConvites envio;@Autowired FilaConvites fila;@Autowired EmissorConvites emissor;
    @Autowired @Qualifier("mailpitTeste") GenericContainer<?> mailpit;
    private final HttpClient http=HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(3)).build();
    private final tools.jackson.databind.json.JsonMapper json=new tools.jackson.databind.json.JsonMapper();
    @AfterEach void limpar(CapturedOutput logs) {
        jdbc.update("DELETE FROM eventos_inbox");jdbc.update("DELETE FROM contas");jdbc.update("DELETE FROM restricoes_pessoa");jdbc.update("DELETE FROM protecoes_pessoa");jdbc.update("DELETE FROM auditoria_ativacao");
        http.close();assertThat(logs.getAll().contains("#token=")).isFalse();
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
        var hash=jdbc.queryForObject("SELECT senha_hash FROM credenciais WHERE conta_id=?",String.class,conta);assertThat(senhas.conferir(password,hash)).isTrue();
        assertThat(jdbc.queryForObject("SELECT estado FROM tokens_ativacao WHERE conta_id=?",String.class,conta)).isEqualTo("CONSUMIDO");
        assertThat(jdbc.queryForObject("SELECT count(*) FROM auditoria_ativacao WHERE conta_id=? AND operacao='ATIVACAO'",Long.class,conta)).isEqualTo(1);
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

}
