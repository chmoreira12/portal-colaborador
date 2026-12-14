package br.com.portalcolaborador.identidade.convite;
import org.springframework.context.annotation.*;
import org.springframework.scheduling.annotation.*;
@Configuration(proxyBeanMethods=false)
@EnableScheduling
@Profile("!test & !recuperacao")
public class AgendaConvites {
    private final java.util.concurrent.atomic.AtomicLong ultimoAlerta=new java.util.concurrent.atomic.AtomicLong();
    private final EnvioConvites envio;
    public AgendaConvites(EnvioConvites envio) { this.envio=envio; }
    @Scheduled(fixedDelayString="${portal.convites.polling:1000}")
    void executar() {
        try { envio.executar(); }
        catch(RuntimeException ex) {
            long now=System.currentTimeMillis(),previous=ultimoAlerta.get();
            if(now-previous>=30000 && ultimoAlerta.compareAndSet(previous,now)) { org.slf4j.LoggerFactory.getLogger(AgendaConvites.class).warn("NOTIFICACOES_INDISPONIVEIS"); }
        }
    }
}
