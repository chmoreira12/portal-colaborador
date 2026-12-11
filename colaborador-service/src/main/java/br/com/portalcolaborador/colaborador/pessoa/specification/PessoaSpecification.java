package br.com.portalcolaborador.colaborador.pessoa.specification;
import java.util.ArrayList;
import java.util.Locale;
import br.com.portalcolaborador.colaborador.pessoa.dto.PessoaFiltro;
import br.com.portalcolaborador.colaborador.pessoa.entity.*;
import jakarta.persistence.criteria.Predicate;
import org.springframework.data.jpa.domain.Specification;
public final class PessoaSpecification {
    private PessoaSpecification() { }
    public static Specification<Pessoa> comFiltro(PapelPessoa papel, PessoaFiltro filtro) {
        return (root, query, cb) -> {
            var predicates = new ArrayList<Predicate>();
            predicates.add(cb.equal(root.get("papel"), papel));
            if (filtro.nome() != null) {
                var literal = filtro.nome().toLowerCase(Locale.ROOT).replace("!", "!!").replace("%", "!%")
                        .replace("_", "!_");
                predicates.add(cb.like(cb.lower(root.get("nome")), "%" + literal + "%", '!'));
            }
            if (filtro.situacao() != null) { predicates.add(cb.equal(root.get("situacao"), filtro.situacao())); }
            if (filtro.setorId() != null) { predicates.add(cb.equal(root.get("setor").get("id"), filtro.setorId())); }
            return cb.and(predicates.toArray(Predicate[]::new));
        };
    }
}
