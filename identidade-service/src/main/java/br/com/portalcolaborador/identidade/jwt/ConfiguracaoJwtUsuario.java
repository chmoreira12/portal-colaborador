package br.com.portalcolaborador.identidade.jwt;
import br.com.portalcolaborador.security.common.AutenticacaoJwtUsuario;
import br.com.portalcolaborador.security.common.PerfilJwtUsuario;
import java.time.Clock;
import java.util.Set;
import org.springframework.boot.context.properties.*;
import org.springframework.context.annotation.*;
import org.springframework.security.oauth2.jwt.*;
import org.springframework.security.oauth2.jose.jws.SignatureAlgorithm;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationConverter;
@Configuration(proxyBeanMethods=false)
@EnableConfigurationProperties(ConfiguracaoJwtUsuario.ChavesBloqueadas.class)
public class ConfiguracaoJwtUsuario {
    @ConfigurationProperties("portal.jwt-usuario")
    public record ChavesBloqueadas(Set<String> kidsBloqueados) {
        public ChavesBloqueadas {kidsBloqueados=kidsBloqueados==null?Set.of():Set.copyOf(kidsBloqueados);if(kidsBloqueados.stream().anyMatch(k->!k.matches("[A-Za-z0-9_-]{1,64}"))){throw new IllegalArgumentException("KIDS_BLOQUEADOS_INVALIDOS");}}
    }
    @Bean("decoderUsuario") JwtDecoder decoderUsuario(ChavesAssinatura chaves,PoliticaTokens politica,ChavesBloqueadas bloqueadas,Clock clock) {
        var decoder=NimbusJwtDecoder.withJwkSource(chaves.publicSource()).jwsAlgorithm(SignatureAlgorithm.RS256).build();
        PerfilJwtUsuario.configurar(decoder,politica.emissor(),politica.audiencia(),politica.acesso(),clock,bloqueadas.kidsBloqueados());
        return value->{try{return decoder.decode(value);}catch(JwtException invalid){throw new BadJwtException("TOKEN_USUARIO_INVALIDO");}};
    }
    @Bean("authoritiesUsuario") JwtAuthenticationConverter authoritiesUsuario(VerificacaoSessaoUsuario verificacao){return AutenticacaoJwtUsuario.converter(verificacao::verificar);}
    @Bean AutenticacaoJwtUsuario autenticacaoJwtUsuario(@org.springframework.beans.factory.annotation.Qualifier("decoderUsuario") org.springframework.security.oauth2.jwt.JwtDecoder decoder,VerificacaoSessaoUsuario verificacao){
        return new AutenticacaoJwtUsuario(decoder,verificacao::verificar);
    }
}
