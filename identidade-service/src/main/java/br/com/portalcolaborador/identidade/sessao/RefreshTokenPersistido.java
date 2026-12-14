package br.com.portalcolaborador.identidade.sessao;

import java.time.Instant;
import java.util.UUID;

/** Recebe somente SHA-256 hexadecimal canônico, nunca o token original. */
public record RefreshTokenPersistido(UUID id, UUID sessaoId, String hash, Instant emitidoEm,
        Instant expiraEm, Instant consumidoEm, Instant revogadoEm) {
    @Override public String toString() { return "REFRESH_PROTEGIDO"; }
}
