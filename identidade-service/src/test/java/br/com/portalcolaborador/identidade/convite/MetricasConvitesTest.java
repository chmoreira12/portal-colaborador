package br.com.portalcolaborador.identidade.convite;
import org.junit.jupiter.api.Test;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import io.micrometer.core.instrument.simple.SimpleMeterRegistry;
import static org.assertj.core.api.Assertions.*;
import static org.mockito.Mockito.*;
class MetricasConvitesTest {
    @Test void shouldCountOnlyCommittedChangesWithNoPersonalLabels() {
        var registry=new SimpleMeterRegistry();
        try {
            var metrics=new MetricasConvites(registry,mock(JdbcTemplate.class));TransactionSynchronizationManager.initSynchronization();
            metrics.auditoria("EMISSAO");metrics.enviado();assertThat(registry.get("portal.convites.gerados").counter().count()).isZero();
            for(var sync:TransactionSynchronizationManager.getSynchronizations()) { sync.afterCommit(); }
            assertThat(registry.get("portal.convites.gerados").counter().count()).isEqualTo(1);assertThat(registry.get("portal.notificacoes.confirmadas").counter().count()).isEqualTo(1);
            for(var meter:registry.getMeters()) { assertThat(meter.getId().getTags()).isEmpty(); }
        } finally {TransactionSynchronizationManager.clearSynchronization();registry.close();}
    }
    @Test void shouldReportUnavailableGaugeWithoutSensitiveExceptions() {
        var registry=new SimpleMeterRegistry();
        try {
            var jdbc=mock(JdbcTemplate.class);when(jdbc.queryForObject(anyString(),eq(Double.class))).thenThrow(new IllegalStateException("private-data"));
            new MetricasConvites(registry,jdbc);assertThat(registry.get("portal.notificacoes.pendentes").gauge().value()).isNaN();
        } finally {registry.close();}
    }
}
