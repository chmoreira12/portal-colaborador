package br.com.portalcolaborador.identidade.oauth2;
import java.nio.file.Path;
import br.com.portalcolaborador.identidade.jwt.PoliticaTokens;
import org.junit.jupiter.api.Test;
import static org.assertj.core.api.Assertions.*;
class ConfiguracaoAuthorizationServerTest {
    @Test void shouldPrepareExplicitIssuerAndContractualPathsWithoutHttpConfiguration() {
        var settings=new ConfiguracaoAuthorizationServer().authorizationServerSettings(new PoliticaTokens("https://identity.example.com","portal-api",Path.of("chave-nao-carregada"),"teste",null,null,null));
        assertThat(settings.getIssuer()).isEqualTo("https://identity.example.com");
        assertThat(settings.isMultipleIssuersAllowed()).isFalse();
        assertThat(settings.getTokenEndpoint()).isEqualTo("/oauth2/token");assertThat(settings.getJwkSetEndpoint()).isEqualTo("/oauth2/jwks");
    }
    @Test void shouldRejectMissingOrInsecureIssuerRatherThanInferItFromRequest() {
        for(String issuer:new String[]{null,"","http://identity.example.com"}) {
            assertThatThrownBy(()->new PoliticaTokens(issuer,"portal-api",Path.of("chave-nao-carregada"),"teste",null,null,null))
                .isInstanceOf(IllegalArgumentException.class).hasMessage("CONFIGURACAO_TOKENS_INVALIDA");
        }
    }
}
