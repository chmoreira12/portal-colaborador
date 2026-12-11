package br.com.portalcolaborador.colaborador.setor.service;

import java.util.Set;

import br.com.portalcolaborador.colaborador.setor.exception.ConsultaSetorInvalidaException;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;

public final class SetorPaginacao {

    private static final Set<String> ORDENACOES = Set.of("nome", "sigla", "situacao", "criadoEm", "id");

    private SetorPaginacao() {
    }

    public static Pageable padrao() {
        return validar(PageRequest.of(0, 20));
    }

    public static Pageable validar(Pageable pageable) {
        return br.com.portalcolaborador.colaborador.common.pagination.Paginacao.validar(
                pageable, ORDENACOES, ConsultaSetorInvalidaException::new);
    }
}
