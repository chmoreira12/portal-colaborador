package br.com.portalcolaborador.colaborador.idempotencia;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicInteger;
import br.com.portalcolaborador.colaborador.setor.dto.*;
import br.com.portalcolaborador.colaborador.setor.entity.SituacaoSetor;
import org.junit.jupiter.api.Test;
import tools.jackson.databind.json.JsonMapper;
import static org.assertj.core.api.Assertions.*;
import static org.mockito.Mockito.*;
import static org.mockito.ArgumentMatchers.*;

class IdempotenciaComandosTest {
    private final JsonMapper json = JsonMapper.builder().build();
    private final EntradaCanonica canonical = new EntradaCanonica(json);
    private final IdempotenciaRepository repository = mock(IdempotenciaRepository.class);
    private final IdempotenciaComandos service = new IdempotenciaComandos(repository, canonical, json, new IdempotenciaProperties());
    private final IdentidadeComando scope = IdentidadeComando.setor(new ContextoComando(UUID.randomUUID(), UUID.randomUUID()));
    private final SetorCreateRequest input = new SetorCreateRequest("Nome", "UNIT_IDEMP", null, SituacaoSetor.ATIVO);
    private final SetorResponse response = new SetorResponse(UUID.randomUUID(), "Nome", "UNIT_IDEMP", null, SituacaoSetor.ATIVO,
            Instant.parse("2026-12-11T15:00:00Z"), 0L);

    @Test
    void shouldPersistOriginalSnapshotOnlyWhenReservationIsAcquired() {
        when(repository.reservar(any(UUID.class), eq(scope), eq(canonical.hash(input, null)), eq("SETOR"))).thenReturn(true);
        assertThat(service.executar(scope, input, null, SetorResponse.class, () -> response)).isSameAs(response);
        var completed = org.mockito.ArgumentCaptor.forClass(Instant.class);
        var expires = org.mockito.ArgumentCaptor.forClass(Instant.class);
        verify(repository).concluir(any(UUID.class), eq(json.writeValueAsString(response)), isNull(), completed.capture(), expires.capture());
        assertThat(java.time.Duration.between(completed.getValue(), expires.getValue())).isEqualTo(java.time.Duration.ofDays(7));
    }
    @Test
    void shouldReplayPersistedResultWithoutInvokingMutationOrCompletingAgain() {
        when(repository.bloquear(scope)).thenReturn(List.of(new ResultadoIdempotente(UUID.randomUUID(), canonical.hash(input, 3L),
                "SETOR", json.writeValueAsString(response), "CONCLUIDA")));
        var calls = new AtomicInteger();
        var result = service.executar(scope, input, 3L, SetorResponse.class, () -> { calls.incrementAndGet(); return response; });
        assertThat(result).isEqualTo(response);
        assertThat(calls.get()).isZero();
        verify(repository, never()).concluir(any(), any(), any(), any(), any());
    }
    @Test
    void shouldRejectConflictingContentAndUnsupportedPayloadWithoutMutation() {
        when(repository.bloquear(scope)).thenReturn(List.of(new ResultadoIdempotente(UUID.randomUUID(), "a".repeat(64), "SETOR", null, "CONCLUIDA")));
        assertThatThrownBy(() -> service.executar(scope, input, null, SetorResponse.class,
                () -> { throw new AssertionError("Não executar mutação conflitante."); })).isInstanceOf(ChaveIdempotenciaConflitanteException.class);
        assertThatThrownBy(() -> service.executar(scope, java.util.Map.of("senha", "ficticia"), null, SetorResponse.class, () -> response))
                .isInstanceOf(IllegalArgumentException.class);
    }
}
