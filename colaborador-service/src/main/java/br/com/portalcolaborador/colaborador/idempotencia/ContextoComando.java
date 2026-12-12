package br.com.portalcolaborador.colaborador.idempotencia;
import java.util.Objects;
import java.util.UUID;
/** Contexto interno. Na API futura, ator deverá vir exclusivamente da autenticação. */
public record ContextoComando(UUID ator, UUID chave) {
    public ContextoComando { Objects.requireNonNull(ator); Objects.requireNonNull(chave); }
}
