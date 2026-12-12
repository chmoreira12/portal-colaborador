package br.com.portalcolaborador.colaborador.outbox;
import java.time.Duration;
import java.util.concurrent.ThreadLocalRandom;
import org.springframework.stereotype.Component;
@Component
public class BackoffOutbox {
    private final OutboxProperties properties;
    public BackoffOutbox(OutboxProperties properties) { this.properties = properties; }
    public Duration atraso(long tentativas) {
        long initial = properties.getBackoffInicial().toMillis(), max = properties.getBackoffMaximo().toMillis();
        long teto = initial;
        for (int i = 1; i < Math.min(tentativas, 63) && teto < max; i++) { teto = teto > max / 2 ? max : teto * 2; }
        teto = Math.min(max, teto);
        return Duration.ofMillis(ThreadLocalRandom.current().nextLong(Math.max(1, teto / 2), teto + 1));
    }
}
