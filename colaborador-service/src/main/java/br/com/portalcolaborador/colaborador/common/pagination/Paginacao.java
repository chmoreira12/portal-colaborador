package br.com.portalcolaborador.colaborador.common.pagination;
import java.util.Set;
import java.util.function.Supplier;
import org.springframework.data.domain.*;

public final class Paginacao {
    private Paginacao() { }
    public static Pageable validar(Pageable pageable, Set<String> permitidas, Supplier<? extends RuntimeException> invalida) {
        if (pageable == null || pageable.isUnpaged()) { throw invalida.get(); }
        int page = pageable.getPageNumber();
        int size = pageable.getPageSize();
        if (page < 0 || size < 1 || size > 100 || (long) page * size > Integer.MAX_VALUE) { throw invalida.get(); }
        var sort = pageable.getSort().isUnsorted() ? Sort.by("nome") : pageable.getSort();
        for (var order : sort) {
            if (!permitidas.contains(order.getProperty())) { throw invalida.get(); }
        }
        if (sort.getOrderFor("id") == null) { sort = sort.and(Sort.by("id")); }
        return PageRequest.of(page, size, sort);
    }
}
