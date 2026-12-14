package br.com.portalcolaborador.identidade.jwt;

import java.net.URI;
import java.nio.file.Path;
import java.time.Duration;
import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties("portal.autenticacao")
public record PoliticaTokens(String emissor,String audiencia,Path arquivoChaves,String kidAtivo,
        Duration acesso,Duration refresh,Duration absoluta) {
    public PoliticaTokens {
        try {
            acesso=acesso==null?Duration.ofMinutes(5):acesso;
            refresh=refresh==null?Duration.ofDays(7):refresh;
            absoluta=absoluta==null?Duration.ofDays(30):absoluta;
            var uri=URI.create(emissor);
            if(!"https".equals(uri.getScheme()) || uri.getHost()==null || uri.getUserInfo()!=null || uri.getFragment()!=null
                || uri.getQuery()!=null || audiencia==null || !audiencia.matches("[A-Za-z0-9][A-Za-z0-9:/.=_-]{0,199}")
                || arquivoChaves==null || kidAtivo==null || !kidAtivo.matches("[A-Za-z0-9_-]{1,64}")
                || acesso.compareTo(Duration.ofSeconds(1))<0 || acesso.compareTo(Duration.ofMinutes(15))>0
                || refresh.compareTo(acesso)<0 || refresh.compareTo(Duration.ofDays(30))>0
                || absoluta.compareTo(refresh)<0 || absoluta.compareTo(Duration.ofDays(90))>0
                || acesso.getNano()!=0 || refresh.getNano()!=0 || absoluta.getNano()!=0) { throw new IllegalArgumentException(); }
        } catch(RuntimeException invalid) { throw new IllegalArgumentException("CONFIGURACAO_TOKENS_INVALIDA"); }
    }
    @Override public String toString() { return "CONFIGURACAO_TOKENS_PROTEGIDA"; }
}
