package br.com.portalcolaborador.colaborador.setor.service;

import java.util.Set;

import br.com.portalcolaborador.colaborador.setor.exception.ConsultaSetorInvalidaException;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;

public final class SetorPaginacao {

    private static final Set<String> ORDENACOES = Set.of("nome", "sigla", "situacao", "criadoEm", "id");

    private SetorPaginacao() {
    }

    public static Pageable padrao() {
        return validar(PageRequest.of(0, 20));
    }

    public static Pageable validar(Pageable pageable) {
        if (pageable == null || pageable.isUnpaged()) {
            throw new ConsultaSetorInvalidaException();
        }
        int page = pageable.getPageNumber();
        int size = pageable.getPageSize();
        if (page < 0 || size < 1 || size > 100 || (long) page * size > Integer.MAX_VALUE) {
            throw new ConsultaSetorInvalidaException();
        }
        var sort = pageable.getSort().isUnsorted() ? Sort.by("nome") : pageable.getSort();
        for (var order : sort) {
            if (!ORDENACOES.contains(order.getProperty())) {
                throw new ConsultaSetorInvalidaException();
            }
        }
        if (sort.getOrderFor("id") == null) {
            sort = sort.and(Sort.by("id"));
        }
        return PageRequest.of(page, size, sort);
    }
}
