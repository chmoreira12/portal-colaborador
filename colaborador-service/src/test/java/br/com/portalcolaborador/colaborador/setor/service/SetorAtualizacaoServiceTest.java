package br.com.portalcolaborador.colaborador.setor.service;

import java.sql.SQLException;
import java.util.Optional;
import java.util.UUID;

import br.com.portalcolaborador.colaborador.setor.dto.SetorUpdateRequest;
import br.com.portalcolaborador.colaborador.setor.entity.Setor;
import br.com.portalcolaborador.colaborador.setor.entity.SituacaoSetor;
import br.com.portalcolaborador.colaborador.setor.exception.SetorNaoEncontradoException;
import br.com.portalcolaborador.colaborador.setor.exception.SiglaDuplicadaException;
import br.com.portalcolaborador.colaborador.setor.exception.VersaoDesatualizadaException;
import br.com.portalcolaborador.colaborador.setor.mapper.SetorMapper;
import br.com.portalcolaborador.colaborador.setor.repository.SetorRepository;
import org.hibernate.exception.ConstraintViolationException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.orm.ObjectOptimisticLockingFailureException;
import org.springframework.test.util.ReflectionTestUtils;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class SetorAtualizacaoServiceTest {
    @Mock private SetorRepository repository;
    @Mock private SetorMapper mapper;
    private SetorService service;
    private final UUID id = UUID.randomUUID();
    private final Setor setor = new Setor("Anterior", "ANT", "Descrição", SituacaoSetor.INATIVO);
    private final SetorUpdateRequest request = new SetorUpdateRequest(" Novo ", " nv ", null);

    @BeforeEach
    void setup() {
        service = new SetorService(repository, mapper);
        ReflectionTestUtils.setField(setor, "versao", 3L);
    }

    @Test
    void shouldLockCheckVersionAndNormalizedUniquenessThenMapFlushAndRespond() {
        when(repository.findByIdForUpdate(id)).thenReturn(Optional.of(setor));
        service.atualizar(id, 3L, request);
        var order = inOrder(repository, mapper);
        order.verify(repository).findByIdForUpdate(id);
        order.verify(repository).existsBySiglaAndIdNot("NV", id);
        order.verify(mapper).update(request, setor);
        order.verify(repository).flush();
        order.verify(mapper).toResponse(setor);
        order.verifyNoMoreInteractions();
    }

    @Test
    void shouldRejectMissingBeforeMapping() {
        when(repository.findByIdForUpdate(id)).thenReturn(Optional.empty());
        assertThatThrownBy(() -> service.atualizar(id, 3L, request))
                .isInstanceOf(SetorNaoEncontradoException.class);
        verifyNoInteractions(mapper);
        verify(repository, never()).flush();
    }

    @Test
    void shouldRejectStaleVersionBeforeCheckingUniquenessOrChangingAnything() {
        when(repository.findByIdForUpdate(id)).thenReturn(Optional.of(setor));
        assertThatThrownBy(() -> service.atualizar(id, 2L, request))
                .isInstanceOf(VersaoDesatualizadaException.class);
        verify(repository).findByIdForUpdate(id);
        verifyNoMoreInteractions(repository);
        verifyNoInteractions(mapper);
    }

    @Test
    void shouldRejectDuplicateBeforeChangingManagedEntity() {
        when(repository.findByIdForUpdate(id)).thenReturn(Optional.of(setor));
        when(repository.existsBySiglaAndIdNot("NV", id)).thenReturn(true);
        assertThatThrownBy(() -> service.atualizar(id, 3L, request))
                .isInstanceOf(SiglaDuplicadaException.class);
        verifyNoInteractions(mapper);
        verify(repository, never()).flush();
    }

    @Test
    void shouldTranslateKnownUniqueViolationFromFlush() {
        var cause = new ConstraintViolationException("interno", new SQLException("interno", "23505"),
                "uk_setores_sigla");
        failFlush(new DataIntegrityViolationException("interno", cause));
        assertThatThrownBy(() -> service.atualizar(id, 3L, request))
                .isInstanceOf(SiglaDuplicadaException.class);
        verify(mapper, never()).toResponse(setor);
    }

    @Test
    void shouldTranslateRecognizedOptimisticConflict() {
        failFlush(new ObjectOptimisticLockingFailureException(Setor.class, id));
        assertThatThrownBy(() -> service.atualizar(id, 3L, request))
                .isInstanceOf(VersaoDesatualizadaException.class);
        verify(mapper, never()).toResponse(setor);
    }

    @Test
    void shouldPropagateUnrelatedIntegrityFailure() {
        var failure = new DataIntegrityViolationException("outra constraint");
        failFlush(failure);
        assertThatThrownBy(() -> service.atualizar(id, 3L, request)).isSameAs(failure);
        verify(mapper, never()).toResponse(setor);
    }

    private void failFlush(RuntimeException failure) {
        when(repository.findByIdForUpdate(id)).thenReturn(Optional.of(setor));
        doThrow(failure).when(repository).flush();
    }
}
