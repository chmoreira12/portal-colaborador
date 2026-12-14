package br.com.portalcolaborador.colaborador.pessoa;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import br.com.portalcolaborador.colaborador.common.pagination.Paginacao;
import br.com.portalcolaborador.colaborador.pessoa.config.DominiosCorporativos;
import br.com.portalcolaborador.colaborador.pessoa.dto.PessoaFiltro;
import br.com.portalcolaborador.colaborador.pessoa.entity.PapelPessoa;
import br.com.portalcolaborador.colaborador.pessoa.exception.*;
import br.com.portalcolaborador.colaborador.pessoa.mapper.PessoaMapper;
import br.com.portalcolaborador.colaborador.pessoa.repository.PessoaRepository;
import br.com.portalcolaborador.colaborador.pessoa.service.PessoaService;
import br.com.portalcolaborador.colaborador.setor.repository.SetorRepository;
import org.junit.jupiter.api.Test;
import org.springframework.data.domain.*;
import static org.mockito.Mockito.*;
import static org.assertj.core.api.Assertions.*;

class PessoaConsultaTest {
    @Test
    void shouldPreserveSortSequenceAddTieBreakAndRejectInvalidPagination() {
        var allowed = Set.of("nome", "matricula", "cargo", "id");
        var defaults = Paginacao.validar(PageRequest.of(0, 20), allowed, ConsultaPessoaInvalidaException::new);
        assertThat(defaults.getSort().toList()).containsExactly(Sort.Order.asc("nome"), Sort.Order.asc("id"));
        var sorted = Paginacao.validar(PageRequest.of(2, 10, Sort.by(Sort.Order.desc("matricula"), Sort.Order.asc("cargo"))),
                allowed, ConsultaPessoaInvalidaException::new);
        assertThat(sorted.getSort().toList()).containsExactly(Sort.Order.desc("matricula"), Sort.Order.asc("cargo"), Sort.Order.asc("id"));
        var explicit = Paginacao.validar(PageRequest.of(0, 20, Sort.by(Sort.Order.desc("id"))), allowed, ConsultaPessoaInvalidaException::new);
        assertThat(explicit.getSort().toList()).containsExactly(Sort.Order.desc("id"));
        for (var invalid : List.of(Pageable.unpaged(), PageRequest.of(0, 101), PageRequest.of(Integer.MAX_VALUE, 100),
                PageRequest.of(0, 20, Sort.by("cpf")))) {
            assertThatThrownBy(() -> Paginacao.validar(invalid, allowed, ConsultaPessoaInvalidaException::new))
                    .isInstanceOf(ConsultaPessoaInvalidaException.class);
        }
        assertThat(new PessoaFiltro(" ", null, null).nome()).isNull();
    }
    @Test
    void shouldUseRoleInLookupAndReturnCorrectEmptyPageMetadata() {
        var repo = mock(PessoaRepository.class);
        var mapper = mock(PessoaMapper.class);
        var service = new PessoaService(repo, mock(SetorRepository.class), mapper, new DominiosCorporativos(),mock(br.com.portalcolaborador.colaborador.bootstrap.ControleBootstrap.class));
        var id = UUID.randomUUID();
        when(repo.findByIdAndPapel(id, PapelPessoa.GERENTE)).thenReturn(Optional.empty());
        assertThatThrownBy(() -> service.buscarGerentePorId(id)).isInstanceOf(PessoaNaoEncontradaException.class);
        verify(repo).findByIdAndPapel(id, PapelPessoa.GERENTE);
        when(repo.findAll(org.mockito.ArgumentMatchers.<org.springframework.data.jpa.domain.Specification<br.com.portalcolaborador.colaborador.pessoa.entity.Pessoa>>any(), any(Pageable.class)))
                .thenReturn(new PageImpl<>(List.of(), PageRequest.of(3, 2), 5));
        var response = service.listarColaboradores(new PessoaFiltro(null, null, null), PageRequest.of(3, 2));
        assertThat(response.items()).isEmpty();
        assertThat(response.page()).isEqualTo(3);
        assertThat(response.size()).isEqualTo(2);
        assertThat(response.totalElements()).isEqualTo(5);
        assertThat(response.totalPages()).isEqualTo(3);
        verifyNoInteractions(mapper);
    }
}
