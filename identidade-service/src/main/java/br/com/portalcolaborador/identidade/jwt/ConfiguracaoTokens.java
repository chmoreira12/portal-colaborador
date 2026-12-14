package br.com.portalcolaborador.identidade.jwt;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.*;
@Configuration(proxyBeanMethods=false)
@EnableConfigurationProperties(PoliticaTokens.class)
public class ConfiguracaoTokens {
    @Bean ChavesAssinatura chavesAssinatura(PoliticaTokens politica) { return new ChavesAssinatura(politica); }
}
