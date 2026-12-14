package br.com.portalcolaborador.identidade.convite;

import java.net.URI;
import java.time.Clock;
import java.util.Base64;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.env.Environment;

@Configuration(proxyBeanMethods=false)
@EnableConfigurationProperties(ConfiguracaoConvites.Parametros.class)
public class ConfiguracaoConvites {
    @Bean Clock relogioConvites() { return Clock.systemUTC(); }
    @Bean("parametrosConvitesValidados") ConfiguracaoValidada configuracaoConvites(Parametros p,Environment env) {
        try {
            var origin=URI.create(p.origem);var from=new jakarta.mail.internet.InternetAddress(p.remetente,true);from.validate();
            int port=env.getProperty("spring.mail.port",Integer.class,587);
            boolean local=p.local && java.util.Arrays.stream(env.getActiveProfiles()).anyMatch(x->x.equals("dev")||x.equals("test"));
            if(port<1 || port>65535 || origin.getPort()==0 || origin.getPort()>65535 || origin.getHost()==null || origin.getRawUserInfo()!=null || origin.getRawQuery()!=null || origin.getRawFragment()!=null
                    || !(origin.getRawPath()==null || origin.getRawPath().isEmpty())
                    || !("https".equals(origin.getScheme()) || local && "http".equals(origin.getScheme()) && java.util.Set.of("localhost","127.0.0.1","[::1]").contains(origin.getHost()))
                    || p.chave==null || Base64.getDecoder().decode(p.chave).length!=32 || p.versaoChave==null || !p.versaoChave.matches("[a-zA-Z0-9_-]{1,40}")
                    || p.custo<10 || p.custo>14 || p.lote<1 || p.lote>100 || p.polling<1000 || p.lease<30 || p.lease>300 || p.backoff<1 || p.backoff>60
                    || p.timeoutSmtp<100 || p.timeoutSmtp>5000 || p.lease*1000<=p.timeoutSmtp*3+10000
                    || env.getProperty("spring.mail.host","").isBlank()
                    || env.getProperty("spring.mail.properties.mail.debug",Boolean.class,false)
                    || !local && (env.getProperty("spring.mail.username","").isBlank() || env.getProperty("spring.mail.password","").isBlank())
                    || !local && !(env.getProperty("spring.mail.properties.mail.smtp.auth",Boolean.class,false)
                        && (env.getProperty("spring.mail.properties.mail.smtp.starttls.required",Boolean.class,false)
                        || env.getProperty("spring.mail.properties.mail.smtp.ssl.enable",Boolean.class,false)))) {
                throw new IllegalArgumentException();
            }
            return new ConfiguracaoValidada(p);
        } catch(Exception ex) { throw new IllegalStateException("CONFIGURACAO_CONVITES_INVALIDA"); }
    }
    /** Sem toString gerado: contém segredo externo. */
    public static final class ConfiguracaoValidada {
        private final Parametros parametros;
        ConfiguracaoValidada(Parametros parametros) { this.parametros=parametros; }
        public Parametros parametros() { return parametros; }
    }
    @ConfigurationProperties("portal.convites")
    public static class Parametros {
        private String chave,versaoChave,origem,remetente;
        private java.util.Map<String,String> chavesAnteriores=new java.util.HashMap<>();
        public java.util.Map<String,String> getChavesAnteriores(){return chavesAnteriores;}
        public void setChavesAnteriores(java.util.Map<String,String> value){chavesAnteriores=value;}
        private boolean local;
        private int custo=12,lote=20,lease=60,backoff=5,timeoutSmtp=3000;
        private long polling=1000;
        public String getChave(){return chave;} public void setChave(String v){chave=v;}
        public String getVersaoChave(){return versaoChave;} public void setVersaoChave(String v){versaoChave=v;}
        public String getOrigem(){return origem;} public void setOrigem(String v){origem=v;}
        public String getRemetente(){return remetente;} public void setRemetente(String v){remetente=v;}
        public boolean isLocal(){return local;} public void setLocal(boolean v){local=v;}
        public int getCusto(){return custo;} public void setCusto(int v){custo=v;}
        public int getLote(){return lote;} public void setLote(int v){lote=v;}
        public int getLease(){return lease;} public void setLease(int v){lease=v;}
        public int getBackoff(){return backoff;} public void setBackoff(int v){backoff=v;}
        public long getPolling(){return polling;} public void setPolling(long v){polling=v;}
        public int getTimeoutSmtp(){return timeoutSmtp;} public void setTimeoutSmtp(int v){timeoutSmtp=v;}
    }
}
