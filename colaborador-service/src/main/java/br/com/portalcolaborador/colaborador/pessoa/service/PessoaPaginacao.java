package br.com.portalcolaborador.colaborador.pessoa.service;
import java.util.Set;
import br.com.portalcolaborador.colaborador.common.pagination.Paginacao;
import br.com.portalcolaborador.colaborador.pessoa.exception.ConsultaPessoaInvalidaException;
import org.springframework.data.domain.*;
public final class PessoaPaginacao {
    private static final Set<String> ORDENACOES = Set.of("nome", "matricula", "cargo", "dataAdmissao", "situacao", "criadoEm", "id");
    private PessoaPaginacao() { }
    public static Pageable validar(Pageable pageable) { return Paginacao.validar(pageable, ORDENACOES, ConsultaPessoaInvalidaException::new); }
}
