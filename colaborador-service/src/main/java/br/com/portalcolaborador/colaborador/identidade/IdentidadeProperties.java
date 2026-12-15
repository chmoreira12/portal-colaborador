package br.com.portalcolaborador.colaborador.identidade;

import java.net.URI;
import java.time.Duration;
import java.util.Set;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;
import org.springframework.core.env.Environment;

@ConfigurationProperties("portal.identidade")
public record IdentidadeProperties(URI baseUrl, URI tokenUrl, String clientId, String secret,
        @DefaultValue("false") boolean permitirHttpLocal,
        @DefaultValue("300ms") Duration conexao, @DefaultValue("700ms") Duration resposta,
        @DefaultValue("1s") Duration tokenTimeout, @DefaultValue("3s") Duration orcamento,
        @DefaultValue("200ms") Duration esperaToken, @DefaultValue("30s") Duration margemToken, @DefaultValue("sessoes:validar") String scope) {
    public void validar(Environment environment) {
        if(!"sessoes:validar".equals(scope) || baseUrl==null || tokenUrl==null || clientId==null || !clientId.matches("[a-z][a-z0-9-]{2,99}") || secret==null
                || secret.length()<16 || secret.getBytes(java.nio.charset.StandardCharsets.UTF_8).length>72) {throw invalida();}
        boolean local=permitirHttpLocal && environment.matchesProfiles("dev","test") && !environment.matchesProfiles("prod","staging");
        validarUri(baseUrl,local);validarUri(tokenUrl,local);
        if(!baseUrl.resolve("/oauth2/token").equals(tokenUrl) || !(baseUrl.getPath().isEmpty() || baseUrl.getPath().equals("/"))) {throw invalida();}
        for(Duration duration: new Duration[]{conexao,resposta,tokenTimeout,orcamento,esperaToken,margemToken}) {
            if(duration==null || duration.isNegative() || duration.isZero()) {throw invalida();}
        }
        if(orcamento.compareTo(Duration.ofSeconds(10))>0 || conexao.compareTo(orcamento)>0 || resposta.compareTo(orcamento)>0
                || tokenTimeout.compareTo(orcamento)>0 || esperaToken.compareTo(orcamento)>0 || margemToken.compareTo(Duration.ofMinutes(1))>0) {throw invalida();}
    }
    private static void validarUri(URI uri,boolean local) {
        if(uri.getHost()==null || uri.getRawUserInfo()!=null || uri.getRawQuery()!=null || uri.getRawFragment()!=null
                || !("https".equals(uri.getScheme()) || local && "http".equals(uri.getScheme()) && Set.of("localhost","127.0.0.1","[::1]").contains(uri.getHost()))) {throw invalida();}
    }
    private static IllegalArgumentException invalida(){return new IllegalArgumentException("CONFIGURACAO_IDENTIDADE_INVALIDA");}
    @Override public String toString(){return "CONFIGURACAO_IDENTIDADE_PROTEGIDA";}
}
