package br.com.portalcolaborador.colaborador.setor.service;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.stream.Stream;

import br.com.portalcolaborador.colaborador.common.dto.PageResponse;
import br.com.portalcolaborador.colaborador.setor.dto.SetorFiltro;
import br.com.portalcolaborador.colaborador.setor.dto.SetorResponse;
import br.com.portalcolaborador.colaborador.setor.dto.SetorResumoResponse;
import br.com.portalcolaborador.colaborador.setor.entity.Setor;
import br.com.portalcolaborador.colaborador.setor.entity.SituacaoSetor;
import br.com.portalcolaborador.colaborador.setor.exception.ConsultaSetorInvalidaException;
import br.com.portalcolaborador.colaborador.setor.exception.SetorNaoEncontradoException;
import br.com.portalcolaborador.colaborador.setor.mapper.SetorMapper;
import br.com.portalcolaborador.colaborador.setor.repository.SetorRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.ArgumentCaptor;
import org.mockito.ArgumentMatchers;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class SetorConsultaServiceTest {

    @Mock
    private SetorRepository repository;

    @Mock
    private SetorMapper mapper;

    private SetorService service;
    private final SetorFiltro filtro = new SetorFiltro(null, null, null);

    @BeforeEach
    void createService() {
        service = new SetorService(repository, mapper);
    }

    @Test
    void shouldFindByIdAndMapFullResponse() {
        var id = UUID.randomUUID();
        var setor = new Setor("Nome", "TI", null, SituacaoSetor.INATIVO);
        var expected = new SetorResponse(id, "Nome", "TI", null, SituacaoSetor.INATIVO, Instant.EPOCH, 0L);
        when(repository.findById(id)).thenReturn(Optional.of(setor));
        when(mapper.toResponse(setor)).thenReturn(expected);

        assertThat(service.buscarPorId(id)).isSameAs(expected);
        verify(repository).findById(id);
        verify(mapper).toResponse(setor);
    }

    @Test
    void shouldRejectMissingIdWithoutCallingMapper() {
        var id = UUID.randomUUID();
        when(repository.findById(id)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.buscarPorId(id))
                .isInstanceOf(SetorNaoEncontradoException.class).hasMessage("Setor não encontrado.");
        verify(repository).findById(id);
        verifyNoInteractions(mapper);
    }

    @Test
    void shouldMapContentAndPageMetadataPreservingSortPriorityAndAddingId() {
        var first = new Setor("Primeiro", "A", null, SituacaoSetor.ATIVO);
        var second = new Setor("Segundo", "B", null, SituacaoSetor.INATIVO);
        var firstDto = new SetorResumoResponse(UUID.randomUUID(), "Primeiro", "A", SituacaoSetor.ATIVO);
        var secondDto = new SetorResumoResponse(UUID.randomUUID(), "Segundo", "B", SituacaoSetor.INATIVO);
        var pageable = PageRequest.of(1, 2, Sort.by(Sort.Order.desc("sigla"), Sort.Order.asc("nome")));
        when(repository.findAll(ArgumentMatchers.<Specification<Setor>>any(), any(Pageable.class)))
                .thenReturn(new PageImpl<>(List.of(first, second), pageable, 5));
        when(mapper.toResumoResponse(first)).thenReturn(firstDto);
        when(mapper.toResumoResponse(second)).thenReturn(secondDto);

        assertThat(service.listar(filtro, pageable)).isEqualTo(
                new PageResponse<>(List.of(firstDto, secondDto), 1, 2, 5, 3));

        var captured = capturePageable();
        assertThat(captured.getSort().toList()).containsExactly(
                Sort.Order.desc("sigla"), Sort.Order.asc("nome"), Sort.Order.asc("id"));
        assertThat(captured.getPageNumber()).isEqualTo(1);
        assertThat(captured.getPageSize()).isEqualTo(2);
        verify(mapper).toResumoResponse(first);
        verify(mapper).toResumoResponse(second);
    }

    @Test
    void shouldUseDefaultPageAndSortAndKeepEmptyMetadata() {
        var pageable = SetorPaginacao.padrao();
        when(repository.findAll(ArgumentMatchers.<Specification<Setor>>any(), any(Pageable.class))).thenReturn(Page.empty(pageable));

        assertThat(service.listar(filtro, pageable)).isEqualTo(new PageResponse<>(List.of(), 0, 20, 0, 0));
        assertThat(capturePageable().getSort().toList())
                .containsExactly(Sort.Order.asc("nome"), Sort.Order.asc("id"));
        verifyNoInteractions(mapper);
    }

    @Test
    void shouldUseDefaultSortForUnsortedPageableAndAcceptMaximumSize() {
        var pageable = PageRequest.of(0, 100);
        when(repository.findAll(ArgumentMatchers.<Specification<Setor>>any(), any(Pageable.class))).thenReturn(Page.empty(pageable));

        assertThat(service.listar(filtro, pageable).size()).isEqualTo(100);
        assertThat(capturePageable().getSort().toList())
                .containsExactly(Sort.Order.asc("nome"), Sort.Order.asc("id"));
    }

    @Test
    void shouldPreserveExplicitIdOrderWithoutAddingAnotherId() {
        var sort = Sort.by(Sort.Order.desc("id"), Sort.Order.asc("criadoEm"), Sort.Order.desc("situacao"));
        var pageable = PageRequest.of(0, 20, sort);
        when(repository.findAll(ArgumentMatchers.<Specification<Setor>>any(), any(Pageable.class))).thenReturn(Page.empty(pageable));

        service.listar(filtro, pageable);

        assertThat(capturePageable().getSort()).isEqualTo(sort);
    }

    @Test
    void shouldPreserveTotalMetadataBeyondLastPage() {
        var pageable = PageRequest.of(8, 2);
        when(repository.findAll(ArgumentMatchers.<Specification<Setor>>any(), any(Pageable.class)))
                .thenReturn(new PageImpl<>(List.of(), pageable, 5));

        assertThat(service.listar(filtro, pageable)).isEqualTo(new PageResponse<>(List.of(), 8, 2, 5, 3));
        verifyNoInteractions(mapper);
    }

    @Test
    void shouldRejectUnpagedQueryBeforeRepositoryAccess() {
        assertInvalidPageable(Pageable.unpaged());
    }

    @ParameterizedTest
    @MethodSource("invalidPageValues")
    void shouldRejectInvalidInternalPageValues(int page, int size) {
        var pageable = mock(Pageable.class);
        when(pageable.getPageNumber()).thenReturn(page);
        when(pageable.getPageSize()).thenReturn(size);
        assertInvalidPageable(pageable);
    }

    @ParameterizedTest
    @ValueSource(strings = {"descricao", "versao", "nome.length", "NOME", "nome desc"})
    void shouldRejectNonAllowedSortProperties(String property) {
        assertInvalidPageable(PageRequest.of(0, 20, Sort.by(property)));
    }

    private void assertInvalidPageable(Pageable pageable) {
        assertThatThrownBy(() -> service.listar(filtro, pageable))
                .isInstanceOf(ConsultaSetorInvalidaException.class);
        verifyNoInteractions(repository, mapper);
    }

    private Pageable capturePageable() {
        var captor = ArgumentCaptor.forClass(Pageable.class);
        verify(repository).findAll(ArgumentMatchers.<Specification<Setor>>any(), captor.capture());
        return captor.getValue();
    }

    private static Stream<Arguments> invalidPageValues() {
        return Stream.of(Arguments.of(-1, 20), Arguments.of(0, 0), Arguments.of(0, -1),
                Arguments.of(0, 101), Arguments.of(Integer.MAX_VALUE, 20));
    }
}
