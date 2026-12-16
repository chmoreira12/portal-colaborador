package br.com.portalcolaborador.colaborador.jwt;
import java.net.URI;
import java.time.Duration;
import java.util.Set;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;
import org.springframework.core.env.Environment;
import br.com.portalcolaborador.colaborador.identidade.IdentidadeProperties;
@ConfigurationProperties("portal.jwt-usuario")
public record JwtUsuarioProperties(String emissor,String audiencia,URI jwksUri,@DefaultValue("5m") Duration duracaoMaxima,Set<String> kidsBloqueados) {
    public JwtUsuarioProperties {
        kidsBloqueados=kidsBloqueados==null?Set.of():Set.copyOf(kidsBloqueados);
        try {
            var issuer=URI.create(emissor);
            if(!"https".equals(issuer.getScheme()) || issuer.getHost()==null || issuer.getUserInfo()!=null || issuer.getQuery()!=null || issuer.getFragment()!=null
                || audiencia==null || !audiencia.matches("[A-Za-z0-9][A-Za-z0-9:/.=_-]{0,199}") || jwksUri==null
                || duracaoMaxima==null || duracaoMaxima.getNano()!=0 || duracaoMaxima.compareTo(Duration.ofSeconds(1))<0 || duracaoMaxima.compareTo(Duration.ofMinutes(15))>0
                || kidsBloqueados.stream().anyMatch(k->!k.matches("[A-Za-z0-9_-]{1,64}"))){throw new IllegalArgumentException();}
        }catch(RuntimeException invalid){throw new IllegalArgumentException("CONFIGURACAO_JWT_USUARIO_INVALIDA");}
    }
    public void validar(IdentidadeProperties identidade,Environment environment) {
        identidade.validar(environment);
        if(!jwksUri.equals(identidade.baseUrl().resolve("/oauth2/jwks")) || jwksUri.getPort()>65535 || jwksUri.getPort()==0){throw new IllegalArgumentException("DESTINO_JWKS_INVALIDO");}
    }
}
