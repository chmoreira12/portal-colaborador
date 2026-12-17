package br.com.portalcolaborador.colaborador.jwt;
import br.com.portalcolaborador.security.common.AutenticacaoJwtUsuario;
import org.springframework.context.annotation.*;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationConverter;
import br.com.portalcolaborador.colaborador.identidade.IdentidadeProperties;
@Configuration(proxyBeanMethods=false) @Profile("!bootstrap")
@EnableConfigurationProperties(JwtUsuarioProperties.class)
public class ConfiguracaoJwtUsuario {
    @Bean("decoderUsuario") DecoderUsuarioRemoto decoderUsuario(JwtUsuarioProperties config,IdentidadeProperties identidade,org.springframework.core.env.Environment environment) {
        config.validar(identidade,environment);return new DecoderUsuarioRemoto(config,identidade,java.time.Clock.systemUTC());
    }
    @Bean("authoritiesUsuario") JwtAuthenticationConverter authoritiesUsuario(VerificacaoSessaoUsuario verificacao){return AutenticacaoJwtUsuario.converter(verificacao::verificar);}
    @Bean AutenticacaoJwtUsuario autenticacaoJwtUsuario(@org.springframework.beans.factory.annotation.Qualifier("decoderUsuario") org.springframework.security.oauth2.jwt.JwtDecoder decoder,VerificacaoSessaoUsuario verificacao){
        return new AutenticacaoJwtUsuario(decoder,verificacao::verificar);
    }
}
