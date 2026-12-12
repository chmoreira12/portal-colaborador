package br.com.portalcolaborador.colaborador.outbox;
import java.time.Duration;
import jakarta.validation.constraints.*;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;
import org.springframework.validation.annotation.Validated;
@Component
@Validated
@ConfigurationProperties("portal.outbox")
public class OutboxProperties {
    private boolean schedulingEnabled = true;
    private Duration polling = Duration.ofSeconds(1);
    private int lote = 100;
    private Duration lease = Duration.ofSeconds(45);
    private Duration ackTimeout = Duration.ofSeconds(20);
    private Duration backoffInicial = Duration.ofSeconds(1);
    private Duration backoffMaximo = Duration.ofSeconds(60);
    private Duration retencao = Duration.ofDays(7);
    private Duration limpeza = Duration.ofHours(1);
    private Duration alerta = Duration.ofMinutes(5);
    private Duration janela = Duration.ofSeconds(30);
    public boolean isSchedulingEnabled() { return schedulingEnabled; }
    public void setSchedulingEnabled(boolean value) { schedulingEnabled = value; }
    public Duration getPolling() { return polling; } public void setPolling(Duration value) { polling = value; }
    @Min(1) @Max(1000) public int getLote() { return lote; } public void setLote(int value) { lote = value; }
    public Duration getLease() { return lease; } public void setLease(Duration value) { lease = value; }
    public Duration getAckTimeout() { return ackTimeout; } public void setAckTimeout(Duration value) { ackTimeout = value; }
    public Duration getBackoffInicial() { return backoffInicial; } public void setBackoffInicial(Duration value) { backoffInicial = value; }
    public Duration getBackoffMaximo() { return backoffMaximo; } public void setBackoffMaximo(Duration value) { backoffMaximo = value; }
    public Duration getRetencao() { return retencao; } public void setRetencao(Duration value) { retencao = value; }
    public Duration getLimpeza() { return limpeza; } public void setLimpeza(Duration value) { limpeza = value; }
    public Duration getAlerta() { return alerta; } public void setAlerta(Duration value) { alerta = value; }
    public Duration getJanela() { return janela; } public void setJanela(Duration value) { janela = value; }
    @AssertTrue(message = "Tempos do Outbox inválidos.")
    public boolean isTemposValidos() {
        return java.util.stream.Stream.of(polling, lease, ackTimeout, backoffInicial, backoffMaximo, retencao, limpeza, alerta, janela)
                .allMatch(value -> value != null && value.toMillis() > 0)
                && lease.compareTo(ackTimeout.plusSeconds(10)) > 0
                && backoffInicial.compareTo(backoffMaximo) <= 0 && backoffMaximo.compareTo(Duration.ofSeconds(60)) <= 0
                && retencao.compareTo(Duration.ofDays(1)) >= 0;
    }
}
