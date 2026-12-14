package br.com.portalcolaborador.identidade.continuidade;

import io.micrometer.core.instrument.Gauge;
import io.micrometer.core.instrument.MeterRegistry;
import org.springframework.stereotype.Component;

@Component
public class MetricasContinuidade {
    public MetricasContinuidade(MeterRegistry registry,GerentesAptos aptos) {
        Gauge.builder("identidade.gerentes.aptos",aptos,this::observar).register(registry);
    }
    private double observar(GerentesAptos aptos) {
        try { return aptos.quantidade(); }
        catch (RuntimeException unavailable) { return Double.NaN; }
    }
}
