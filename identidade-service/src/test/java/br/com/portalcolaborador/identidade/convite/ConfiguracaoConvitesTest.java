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
}
