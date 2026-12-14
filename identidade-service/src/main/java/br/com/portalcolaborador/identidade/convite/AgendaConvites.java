package br.com.portalcolaborador.identidade.convite;
import org.springframework.context.annotation.*;
import org.springframework.scheduling.annotation.*;
@Configuration(proxyBeanMethods=false)
@EnableScheduling
@Profile("!test & !recuperacao")
public class AgendaConvites {
    private final EnvioConvites envio;
    public AgendaConvites(EnvioConvites envio) { this.envio=envio; }
    @Scheduled(fixedDelayString="${portal.convites.polling:1000}")
    void executar() {
        try { envio.executar(); }
        catch(RuntimeException ex) { org.slf4j.LoggerFactory.getLogger(AgendaConvites.class).warn("NOTIFICACOES_INDISPONIVEIS"); }
    }
}
