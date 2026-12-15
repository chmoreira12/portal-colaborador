package br.com.portalcolaborador.identidade.oauth2;
import java.time.*;
import java.util.*;
import br.com.portalcolaborador.identidade.jwt.*;
import org.springframework.context.annotation.*;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.security.oauth2.core.*;
import org.springframework.security.oauth2.jwt.*;
import org.springframework.security.oauth2.jose.jws.SignatureAlgorithm;
import org.springframework.security.oauth2.server.authorization.token.JwtGenerator;
@Configuration(proxyBeanMethods=false)
@EnableConfigurationProperties(PoliticaServico.class)
public class ConfiguracaoJwtServico {
    @Bean com.nimbusds.jose.jwk.source.JWKSource<com.nimbusds.jose.proc.SecurityContext> publicJwkSource(ChavesAssinatura chaves) {return chaves.publicSource();}
    @Bean AutorizacoesJwtServico autorizacoesJwtServico() {return new AutorizacoesJwtServico();}
    @Bean JwtGenerator geradorJwtServico(JwtEncoder encoder,ChavesAssinatura keys,PoliticaServico config,PoliticaTokens user,Clock clock) {
        if(config.audienciaInterna().equals(user.audiencia())) {throw new IllegalArgumentException("AUDIENCIAS_DEVEM_SER_DISTINTAS");}
        var generator=new JwtGenerator(encoder);
        generator.setJwtCustomizer(context->{
            var client=context.getRegisteredClient();var now=clock.instant();var expiry=now.plus(client.getTokenSettings().getAccessTokenTimeToLive());
            if(client.getClientSecretExpiresAt()!=null && expiry.isAfter(client.getClientSecretExpiresAt())) {expiry=client.getClientSecretExpiresAt();}
            if(!expiry.isAfter(now)) {throw new JwtEncodingException("CREDENCIAL_CLIENTE_EXPIRADA");}
            context.getJwsHeader().algorithm(SignatureAlgorithm.RS256).keyId(keys.kid()).type("at+jwt");
            context.getClaims().issuer(user.emissor()).subject(client.getClientId()).audience(List.of(config.audienciaInterna()))
                .issuedAt(now).notBefore(now).expiresAt(expiry).id(UUID.randomUUID().toString())
                .claim("client_id",client.getClientId()).claim("client_rev",client.getClientSettings().getSetting(ClientesServico.REVISAO))
                .claim("token_use","service").claim("scope",String.join(" ",new TreeSet<>(context.getAuthorizedScopes())))
                .claims(c->{c.remove("sid");c.remove("roles");});
        });return generator;
    }
    @Bean JwtDecoder decoderServico(ChavesAssinatura keys,PoliticaServico config,PoliticaTokens user,Clock clock,EstadoTokenServico estado) {
        var decoder=NimbusJwtDecoder.withJwkSource(keys.publicSource()).jwsAlgorithm(SignatureAlgorithm.RS256).build();
        var time=new JwtTimestampValidator(Duration.ofSeconds(30));time.setClock(clock);
        decoder.setJwtValidator(new DelegatingOAuth2TokenValidator<>(new JwtTypeValidator("at+jwt"),time,new JwtIssuerValidator(user.emissor()),new PerfilJwtServico(config.audienciaInterna(),clock)));
        return value->{
            var jwt=decoder.decode(value);
            try {if(!estado.atual(jwt)) {throw new BadJwtException("CREDENCIAL_SERVICO_INVALIDA");}}
            catch(org.springframework.dao.DataAccessException | org.springframework.transaction.TransactionException unavailable) {throw new JwtServicoIndisponivelException();}
            return jwt;
        };
    }
}
