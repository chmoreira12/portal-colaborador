package br.com.portalcolaborador.colaborador.outbox;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.EnableScheduling;
import org.springframework.scheduling.annotation.Scheduled;
@Configuration(proxyBeanMethods = false)
@EnableScheduling
@ConditionalOnProperty(prefix = "portal.outbox", name = "scheduling-enabled", havingValue = "true", matchIfMissing = true)
public class AgendamentoOutbox {
    private final PollingOutbox polling;
    public AgendamentoOutbox(PollingOutbox polling) { this.polling = polling; }
    @Scheduled(fixedDelayString = "${portal.outbox.polling:1s}", initialDelayString = "${portal.outbox.polling:1s}")
    public void publicar() { polling.processar(); }
    @Scheduled(fixedDelayString = "${portal.outbox.limpeza:1h}", initialDelayString = "${portal.outbox.limpeza:1h}")
    public void limpar() { polling.limpar(); }
}
