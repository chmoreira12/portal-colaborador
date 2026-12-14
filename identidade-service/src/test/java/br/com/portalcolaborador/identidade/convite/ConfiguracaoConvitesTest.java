package br.com.portalcolaborador.identidade.convite;
import org.junit.jupiter.api.Test;
import org.springframework.mock.env.MockEnvironment;
import static org.assertj.core.api.Assertions.*;
class ConfiguracaoConvitesTest {
    private ConfiguracaoConvites.Parametros parametros() {
        var p=new ConfiguracaoConvites.Parametros();p.setChave(ConfiguracaoTesteConvites.CHAVE);p.setVersaoChave("teste");
        p.setOrigem("http://127.0.0.1:4200");p.setRemetente("portal@example.com");p.setLocal(true);return p;
    }
    private MockEnvironment ambiente() { var e=new MockEnvironment().withProperty("spring.mail.host","127.0.0.1");e.setActiveProfiles("test");return e; }
    @Test void shouldAcceptExplicitLocalConfiguration() { assertThat(new ConfiguracaoConvites().configuracaoConvites(parametros(),ambiente())).isNotNull(); }
    @Test void shouldRejectMissingKeyWithoutEchoingConfiguration() {
        var p=parametros();p.setChave(null);
        assertThatThrownBy(()->new ConfiguracaoConvites().configuracaoConvites(p,ambiente())).hasMessage("CONFIGURACAO_CONVITES_INVALIDA").hasNoCause();
    }
    @Test void shouldRejectProductionHttpAndInsecureSmtp() {
        var p=parametros();var env=ambiente();env.setActiveProfiles("prod");
        assertThatThrownBy(()->new ConfiguracaoConvites().configuracaoConvites(p,env)).hasMessage("CONFIGURACAO_CONVITES_INVALIDA");
        p.setOrigem("https://portal.example.com");
        assertThatThrownBy(()->new ConfiguracaoConvites().configuracaoConvites(p,env)).hasMessage("CONFIGURACAO_CONVITES_INVALIDA");
    }
    @Test void shouldRejectUnsafeCostOrOrigin() {
        var p=parametros();p.setCusto(9);
        assertThatThrownBy(()->new ConfiguracaoConvites().configuracaoConvites(p,ambiente())).hasMessage("CONFIGURACAO_CONVITES_INVALIDA");
        p.setCusto(12);p.setOrigem("http://external.example.com");
        assertThatThrownBy(()->new ConfiguracaoConvites().configuracaoConvites(p,ambiente())).hasMessage("CONFIGURACAO_CONVITES_INVALIDA");
    }
    @Test void shouldAcceptProductionOnlyWithExplicitHttpsAuthenticatedTlsAndCredentials() {
        var p=parametros();p.setLocal(false);p.setOrigem("https://portal.example.com");var e=ambiente();e.setActiveProfiles("prod");
        e.withProperty("spring.mail.properties.mail.smtp.auth","true").withProperty("spring.mail.properties.mail.smtp.starttls.required","true");
        assertThatThrownBy(()->new ConfiguracaoConvites().configuracaoConvites(p,e)).hasMessage("CONFIGURACAO_CONVITES_INVALIDA");
        e.withProperty("spring.mail.username","teste-descartavel").withProperty("spring.mail.password",java.util.UUID.randomUUID().toString());
        assertThat(new ConfiguracaoConvites().configuracaoConvites(p,e)).isNotNull();
    }

    @Test void shouldRejectInvalidSmtpOrFrontendPorts() {
        var p=parametros();var env=ambiente().withProperty("spring.mail.port","0");
        assertThatThrownBy(()->new ConfiguracaoConvites().configuracaoConvites(p,env)).hasMessage("CONFIGURACAO_CONVITES_INVALIDA");
        env.withProperty("spring.mail.port","1025");p.setOrigem("https://portal.example.com:99999");
        assertThatThrownBy(()->new ConfiguracaoConvites().configuracaoConvites(p,env)).hasMessage("CONFIGURACAO_CONVITES_INVALIDA");
    }

}
