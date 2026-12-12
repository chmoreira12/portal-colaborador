package br.com.portalcolaborador.colaborador.idempotencia;
import java.time.Duration;
import jakarta.validation.constraints.NotNull;
import org.hibernate.validator.constraints.time.DurationMin;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;
import org.springframework.validation.annotation.Validated;
@Component
@Validated
@ConfigurationProperties(prefix = "portal.idempotencia")
public class IdempotenciaProperties {
    @NotNull @DurationMin(days = 1) private Duration retencao = Duration.ofDays(7);
    public Duration getRetencao() { return retencao; }
    public void setRetencao(Duration retencao) { this.retencao = retencao; }
}
