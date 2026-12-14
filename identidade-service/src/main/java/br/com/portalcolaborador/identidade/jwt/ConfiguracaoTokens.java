package br.com.portalcolaborador.identidade.jwt;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.*;
@Configuration(proxyBeanMethods=false)
@EnableConfigurationProperties(PoliticaTokens.class)
public class ConfiguracaoTokens {
    @Bean org.springframework.security.oauth2.jwt.JwtEncoder jwtEncoder(ChavesAssinatura chaves) { return chaves.encoder(); }
    @Bean ChavesAssinatura chavesAssinatura(PoliticaTokens politica) { return new ChavesAssinatura(politica); }
}
