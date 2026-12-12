package br.com.portalcolaborador.colaborador.idempotencia;
import java.util.Objects;
import java.util.UUID;
import br.com.portalcolaborador.colaborador.pessoa.entity.PapelPessoa;

public record IdentidadeComando(ContextoComando contexto, String metodo, String recurso) {
    public IdentidadeComando {
        Objects.requireNonNull(contexto);
        if (!("POST".equals(metodo) || "PUT".equals(metodo)) || recurso == null
                || !recurso.matches("(?:setores|pessoas/(?:colaboradores|gerentes)|pessoas/[0-9a-f-]{36})")) {
            throw new IllegalArgumentException("Escopo lógico inválido.");
        }
    }
    public static IdentidadeComando setor(ContextoComando contexto) { return new IdentidadeComando(contexto, "POST", "setores"); }
    public static IdentidadeComando cadastroPessoa(ContextoComando contexto, PapelPessoa papel) {
        Objects.requireNonNull(papel);
        return new IdentidadeComando(contexto, "POST", papel == PapelPessoa.COLABORADOR ? "pessoas/colaboradores" : "pessoas/gerentes");
    }
    // Edição própria e edição por ID devem resolver o mesmo UUID antes desta fábrica.
    public static IdentidadeComando atualizarPessoa(ContextoComando contexto, UUID pessoaId) {
        return new IdentidadeComando(contexto, "PUT", "pessoas/" + Objects.requireNonNull(pessoaId));
    }
}
