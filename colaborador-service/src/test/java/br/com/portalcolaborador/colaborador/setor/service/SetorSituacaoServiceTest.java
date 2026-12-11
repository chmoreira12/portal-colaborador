package br.com.portalcolaborador.colaborador.setor.service;

import java.util.Optional;
import java.util.UUID;

import br.com.portalcolaborador.colaborador.setor.dto.SituacaoRequest;
import br.com.portalcolaborador.colaborador.setor.entity.Setor;
import br.com.portalcolaborador.colaborador.setor.entity.SituacaoSetor;
import br.com.portalcolaborador.colaborador.setor.exception.SetorNaoEncontradoException;
import br.com.portalcolaborador.colaborador.setor.exception.VersaoDesatualizadaException;
import br.com.portalcolaborador.colaborador.setor.mapper.SetorMapper;
import br.com.portalcolaborador.colaborador.setor.repository.SetorRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.dao.DataAccessResourceFailureException;
import org.springframework.test.util.ReflectionTestUtils;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class SetorSituacaoServiceTest {
    @Mock private SetorRepository repository;
    @Mock private SetorMapper mapper;
    private SetorService service;
    private final UUID id = UUID.randomUUID();
    private final Setor setor = new Setor("Original", "ST_UNIT", "Descrição", SituacaoSetor.ATIVO);

    @BeforeEach
    void setup() {
        service = new SetorService(repository, mapper);
        ReflectionTestUtils.setField(setor, "versao", 2L);
    }

    @ParameterizedTest
    @EnumSource(SituacaoSetor.class)
    void shouldChangeOnlyStatusAndFlushBeforeMapping(SituacaoSetor target) {
        setor.setSituacao(target == SituacaoSetor.ATIVO ? SituacaoSetor.INATIVO : SituacaoSetor.ATIVO);
        when(repository.findByIdForUpdate(id)).thenReturn(Optional.of(setor));
        service.alterarSituacao(id, 2L, new SituacaoRequest(target));
        assertThat(setor.getSituacao()).isEqualTo(target);
        assertThat(setor.getNome()).isEqualTo("Original");
        assertThat(setor.getSigla()).isEqualTo("ST_UNIT");
        assertThat(setor.getDescricao()).isEqualTo("Descrição");
        var order = inOrder(repository, mapper);
        order.verify(repository).findByIdForUpdate(id);
        order.verify(repository).flush();
        order.verify(mapper).toResponse(setor);
        order.verifyNoMoreInteractions();
    }

    @Test
    void shouldAvoidFlushForUnchangedStatus() {
        when(repository.findByIdForUpdate(id)).thenReturn(Optional.of(setor));
        service.alterarSituacao(id, 2L, new SituacaoRequest(SituacaoSetor.ATIVO));
        verify(repository, never()).flush();
        verify(mapper).toResponse(setor);
    }

    @Test
    void shouldRejectStaleVersionEvenForUnchangedStatus() {
        when(repository.findByIdForUpdate(id)).thenReturn(Optional.of(setor));
        assertThatThrownBy(() -> service.alterarSituacao(id, 1L, new SituacaoRequest(SituacaoSetor.ATIVO)))
                .isInstanceOf(VersaoDesatualizadaException.class);
        verifyNoInteractions(mapper);
        verify(repository, never()).flush();
    }

    @Test
    void shouldRejectMissingSector() {
        when(repository.findByIdForUpdate(id)).thenReturn(Optional.empty());
        assertThatThrownBy(() -> service.alterarSituacao(id, 2L, new SituacaoRequest(SituacaoSetor.INATIVO)))
                .isInstanceOf(SetorNaoEncontradoException.class);
        verifyNoInteractions(mapper);
    }

    @Test
    void shouldPropagatePersistenceFailureWithoutReturningSuccess() {
        when(repository.findByIdForUpdate(id)).thenReturn(Optional.of(setor));
        var failure = new DataAccessResourceFailureException("indisponibilidade fictícia");
        doThrow(failure).when(repository).flush();
        assertThatThrownBy(() -> service.alterarSituacao(id, 2L, new SituacaoRequest(SituacaoSetor.INATIVO)))
                .isSameAs(failure);
        verifyNoInteractions(mapper);
    }
}
