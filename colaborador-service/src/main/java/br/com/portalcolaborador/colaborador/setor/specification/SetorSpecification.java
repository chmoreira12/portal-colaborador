package br.com.portalcolaborador.colaborador.setor.specification;

import java.util.ArrayList;
import java.util.Locale;

import br.com.portalcolaborador.colaborador.setor.dto.SetorFiltro;
import br.com.portalcolaborador.colaborador.setor.entity.Setor;
import jakarta.persistence.criteria.Predicate;
import org.springframework.data.jpa.domain.Specification;

public final class SetorSpecification {

    private SetorSpecification() {
    }

    public static Specification<Setor> comFiltro(SetorFiltro filtro) {
        return (root, query, builder) -> {
            var predicates = new ArrayList<Predicate>();
            if (filtro.nome() != null) {
                var literal = filtro.nome().toLowerCase(Locale.ROOT)
                        .replace("!", "!!").replace("%", "!%").replace("_", "!_");
                predicates.add(builder.like(builder.lower(root.get("nome")), "%" + literal + "%", '!'));
            }
            if (filtro.sigla() != null) {
                predicates.add(builder.equal(root.get("sigla"), filtro.sigla()));
            }
            if (filtro.situacao() != null) {
                predicates.add(builder.equal(root.get("situacao"), filtro.situacao()));
            }
            return builder.and(predicates.toArray(Predicate[]::new));
        };
    }
}
