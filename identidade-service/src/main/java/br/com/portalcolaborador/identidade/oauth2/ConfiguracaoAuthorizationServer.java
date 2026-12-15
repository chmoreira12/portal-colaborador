package br.com.portalcolaborador.identidade.oauth2;

import br.com.portalcolaborador.identidade.jwt.PoliticaTokens;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.oauth2.server.authorization.settings.AuthorizationServerSettings;

/** Metadados oficiais; não importa configuração de endpoints ou filtros. */
@Configuration(proxyBeanMethods=false)
public class ConfiguracaoAuthorizationServer {
    @Bean public AuthorizationServerSettings authorizationServerSettings(PoliticaTokens politica) {
        return AuthorizationServerSettings.builder().issuer(politica.emissor())
            .tokenEndpoint("/oauth2/token").jwkSetEndpoint("/oauth2/jwks").build();
    }
}
