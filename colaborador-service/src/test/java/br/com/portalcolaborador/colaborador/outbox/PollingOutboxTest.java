package br.com.portalcolaborador.colaborador.outbox;
import java.time.Duration;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import br.com.portalcolaborador.colaborador.idempotencia.LimpezaIdempotencia;
import static org.assertj.core.api.Assertions.*;
import static org.mockito.Mockito.*;
import static org.mockito.ArgumentMatchers.*;
class PollingOutboxTest {
    private final OutboxProperties properties = new OutboxProperties();
    private final AquisicoesOutbox claims = mock(AquisicoesOutbox.class);
    private final PublicadorOutbox publisher = mock(PublicadorOutbox.class);
    private final MetricasOutbox metrics = mock(MetricasOutbox.class);
    private final LimpezaIdempotencia cleanup = mock(LimpezaIdempotencia.class);
    private final PollingOutbox polling = new PollingOutbox(claims,publisher,properties,new BackoffOutbox(properties),metrics,cleanup);
    private final AquisicaoOutbox event = new AquisicaoOutbox(UUID.randomUUID(),UUID.randomUUID(),1,"{}",UUID.randomUUID(),1,false);
    @Test void shouldBoundBatchAndStopOnUnavailableBrokerWithoutDroppingEvent() {
        properties.setLote(2);when(claims.adquirir()).thenReturn(Optional.of(event));
        when(publisher.publicar(event)).thenReturn(PublicadorOutbox.Resultado.CONFIRMADO);
        assertThat(polling.processar()).isEqualTo(2);verify(claims,times(2)).adquirir();
        when(publisher.publicar(event)).thenReturn(PublicadorOutbox.Resultado.KAFKA_INDISPONIVEL);
        assertThat(polling.processar()).isEqualTo(1);
        verify(claims).falhar(eq(event),eq("KAFKA_INDISPONIVEL"),any(Duration.class));
    }
    @Test void shouldNotOverlapReentrantCycleOrStartAfterShutdown() {
        when(claims.adquirir()).thenAnswer(invocation -> { assertThat(polling.processar()).isZero();return Optional.empty(); });
        assertThat(polling.processar()).isZero();polling.encerrar();assertThat(polling.processar()).isZero();
        verify(claims,times(1)).adquirir();
    }
    @Test void shouldKeepBackoffFinitePositiveAndCappedWithoutDiscardAtHighAttemptCounts() {
        var backoff = new BackoffOutbox(properties);
        for (long attempt : new long[]{1,2,6,1000,Long.MAX_VALUE}) {
            assertThat(backoff.atraso(attempt).toMillis()).isBetween(1L,60000L);
        }
        assertThat(properties.isTemposValidos()).isTrue();properties.setLease(Duration.ofSeconds(20));
        assertThat(properties.isTemposValidos()).isFalse();
    }
    @Test void shouldPreserveInvalidLegacyEventAndContinueOtherEligibleAggregates() {
        when(claims.adquirir()).thenReturn(Optional.of(event),Optional.empty());
        when(publisher.publicar(event)).thenReturn(PublicadorOutbox.Resultado.CONTRATO_INVALIDO);
        assertThat(polling.processar()).isEqualTo(1);
        verify(claims).falhar(eq(event),eq("CONTRATO_INVALIDO"),any(Duration.class));
        verify(claims,times(2)).adquirir();verify(claims,never()).limparPublicados(anyInt());
    }
    @Test void shouldKeepRecoverableLeaseWhenPersistenceFails() {
        when(claims.adquirir()).thenThrow(new IllegalStateException("private database failure"));
        assertThat(polling.processar()).isZero();verifyNoInteractions(publisher);
    }
    @Test void shouldCleanInBoundedBatchesAndPreserveSafeLoggingOnFailure() {
        when(claims.limparPublicados(100)).thenReturn(3);when(cleanup.limparLote(100)).thenReturn(2);
        assertThat(polling.limpar()).isEqualTo(5);
        when(claims.limparPublicados(100)).thenThrow(new IllegalStateException("private"));assertThat(polling.limpar()).isZero();
    }
}
