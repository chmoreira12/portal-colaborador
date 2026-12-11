package br.com.portalcolaborador.colaborador.setor.service;

import java.sql.SQLException;
import java.time.Instant;
import java.util.UUID;
import java.util.stream.Stream;

import br.com.portalcolaborador.colaborador.setor.dto.SetorCreateRequest;
import br.com.portalcolaborador.colaborador.setor.dto.SetorResponse;
import br.com.portalcolaborador.colaborador.setor.entity.Setor;
import br.com.portalcolaborador.colaborador.setor.entity.SituacaoSetor;
import br.com.portalcolaborador.colaborador.setor.exception.SiglaDuplicadaException;
import br.com.portalcolaborador.colaborador.setor.mapper.SetorMapper;
import br.com.portalcolaborador.colaborador.setor.repository.SetorRepository;
import org.hibernate.exception.ConstraintViolationException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.dao.DataAccessResourceFailureException;
import org.springframework.dao.DataIntegrityViolationException;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.verifyNoMoreInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class SetorServiceTest {

    @Mock
    private SetorRepository repository;

    @Mock
    private SetorMapper mapper;

    private SetorService service;

    private final SetorCreateRequest request = new SetorCreateRequest(
            " Tecnologia ", " ti ", " Sistemas ", SituacaoSetor.ATIVO);
    private final Setor entity = new Setor("Tecnologia", "TI", "Sistemas", SituacaoSetor.ATIVO);

    @BeforeEach
    void createService() {
        service = new SetorService(repository, mapper);
    }

    @Test
    void shouldCheckNormalizedSiglaAndMapPersistedEntityOnSuccessfulRegistration() {
        var persisted = new Setor("Tecnologia", "TI", "Sistemas", SituacaoSetor.ATIVO);
        var expected = new SetorResponse(UUID.fromString("76b986de-826f-4290-a7f2-4b9d6718e530"),
                "Tecnologia", "TI", "Sistemas", SituacaoSetor.ATIVO,
                Instant.parse("2026-12-10T10:15:30Z"), 0L);
        when(mapper.toEntity(request)).thenReturn(entity);
        when(repository.saveAndFlush(entity)).thenReturn(persisted);
        when(mapper.toResponse(persisted)).thenReturn(expected);

        assertThat(service.cadastrar(request)).isSameAs(expected);

        var order = inOrder(repository, mapper);
        order.verify(repository).existsBySigla("TI");
        order.verify(mapper).toEntity(request);
        order.verify(repository).saveAndFlush(entity);
        order.verify(mapper).toResponse(persisted);
        order.verifyNoMoreInteractions();
    }

    @Test
    void shouldRejectDuplicateBeforeMappingOrSaving() {
        when(repository.existsBySigla("TI")).thenReturn(true);

        assertThatThrownBy(() -> service.cadastrar(request))
                .isInstanceOf(SiglaDuplicadaException.class)
                .hasMessage("Já existe um setor com a sigla informada.");

        verify(repository).existsBySigla("TI");
        verify(repository, never()).saveAndFlush(any(Setor.class));
        verifyNoMoreInteractions(repository);
        verifyNoInteractions(mapper);
    }

    @Test
    void shouldTranslateOnlyKnownConcurrentUniqueViolationInCauseChain() {
        var violation = new ConstraintViolationException("SQL interno fictício",
                new SQLException("segredo-ficticio", "23505"), "uk_setores_sigla");
        failSavingWith(new DataIntegrityViolationException("detalhe interno fictício",
                new IllegalStateException("causa intermediária", violation)));

        assertThatThrownBy(() -> service.cadastrar(request))
                .isInstanceOf(SiglaDuplicadaException.class)
                .hasMessage("Já existe um setor com a sigla informada.")
                .hasMessageNotContaining("segredo-ficticio")
                .hasCauseInstanceOf(DataIntegrityViolationException.class);

        verifyNoResponseOrFurtherRepositoryAccess();
    }

    @ParameterizedTest
    @MethodSource("otherIntegrityViolations")
    void shouldPropagateOtherConstraintOrSqlState(String constraint, String sqlState) {
        var violation = new ConstraintViolationException("uk_setores_sigla no texto não é metadata",
                new SQLException("mensagem fictícia", sqlState), constraint);
        var failure = new DataIntegrityViolationException("violação não reconhecida", violation);
        failSavingWith(failure);

        assertThatThrownBy(() -> service.cadastrar(request)).isSameAs(failure);

        verifyNoResponseOrFurtherRepositoryAccess();
    }

    @Test
    void shouldNotInferConstraintFromPostgresqlMessageWithoutHibernateMetadata() {
        var failure = new DataIntegrityViolationException("uk_setores_sigla",
                new SQLException("duplicate uk_setores_sigla", "23505"));
        failSavingWith(failure);

        assertThatThrownBy(() -> service.cadastrar(request)).isSameAs(failure);

        verifyNoResponseOrFurtherRepositoryAccess();
    }

    @Test
    void shouldPropagateOtherPersistenceFailures() {
        var failure = new DataAccessResourceFailureException("indisponibilidade fictícia");
        failSavingWith(failure);

        assertThatThrownBy(() -> service.cadastrar(request)).isSameAs(failure);

        verifyNoResponseOrFurtherRepositoryAccess();
    }

    private void failSavingWith(RuntimeException failure) {
        when(mapper.toEntity(request)).thenReturn(entity);
        when(repository.saveAndFlush(entity)).thenThrow(failure);
    }

    private void verifyNoResponseOrFurtherRepositoryAccess() {
        verify(repository).existsBySigla("TI");
        verify(repository).saveAndFlush(entity);
        verifyNoMoreInteractions(repository);
        verify(mapper).toEntity(request);
        verify(mapper, never()).toResponse(any(Setor.class));
        verifyNoMoreInteractions(mapper);
    }

    private static Stream<Arguments> otherIntegrityViolations() {
        return Stream.of(
                Arguments.of("uk_outro_cadastro", "23505"),
                Arguments.of("uk_setores_sigla", "23514"),
                Arguments.of(null, "23505"),
                Arguments.of("uk_setores_sigla", null));
    }
}
