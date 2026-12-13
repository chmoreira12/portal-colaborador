package br.com.portalcolaborador.identidade.kafka;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.boot.test.system.*;
import org.springframework.jdbc.core.JdbcTemplate;
import io.micrometer.core.instrument.simple.SimpleMeterRegistry;
import static org.assertj.core.api.Assertions.*;
import static org.mockito.Mockito.*;
@ExtendWith(OutputCaptureExtension.class)
class MetricasResilienciaTest {
    @Test void shouldExposeLowCardinalityMetricsAndThrottleSanitizedAlerts(CapturedOutput output) {
        var registry=new SimpleMeterRegistry();
        try {
            var jdbc=mock(JdbcTemplate.class);when(jdbc.queryForObject(anyString(),eq(Double.class))).thenReturn(2.0);
            var metrics=new MetricasResiliencia(registry,jdbc);
            metrics.falha(FalhaConsumo.Tipo.TRANSITORIA);metrics.falha(FalhaConsumo.Tipo.PERMANENTE);metrics.falha(FalhaConsumo.Tipo.SUSPENSA);
            metrics.isolamentoIndisponivel();metrics.retryAgendado();metrics.quarentena();metrics.quarentena();metrics.dltConfirmada();metrics.dltFalhou();metrics.suspensao();
            metrics.recuperacao("CONCLUIDA");metrics.recuperacao("REJEITADA");
            assertThat(registry.get("portal.identidade.quarentenas.abertas").gauge().value()).isEqualTo(2);
            assertThat(registry.get("portal.identidade.retry.agendados").counter().count()).isEqualTo(1);
            assertThat(registry.get("portal.identidade.dlt.confirmadas").counter().count()).isEqualTo(1);
            assertThat(registry.get("portal.identidade.dlt.falhas").counter().count()).isEqualTo(1);
            assertThat(registry.get("portal.identidade.recuperacoes.aprovadas").counter().count()).isEqualTo(1);
            assertThat(registry.get("portal.identidade.recuperacoes.rejeitadas").counter().count()).isEqualTo(1);
            doThrow(new IllegalStateException("private SQL email=private@empresa.example.com")).when(jdbc).queryForObject(anyString(),eq(Double.class));
            assertThat(registry.get("portal.identidade.pendencias.idade").gauge().value()).isNaN();
            registry.getMeters().forEach(m->assertThat(m.getId().getTags()).isEmpty());
            assertThat(output.getAll().lines().filter(line->line.contains("NOVA_QUARENTENA")).count()).isEqualTo(1);
            assertThat(output.getAll()).doesNotContain("private SQL","private@empresa.example.com");
        } finally { registry.close(); }
    }
}
