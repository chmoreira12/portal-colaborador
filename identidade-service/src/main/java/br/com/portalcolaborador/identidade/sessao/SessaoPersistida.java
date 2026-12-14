package br.com.portalcolaborador.identidade.sessao;

import java.time.Instant;
import java.util.UUID;

/** Estado de armazenamento; não representa autenticação ou concessão de acesso. */
public record SessaoPersistida(UUID id, UUID contaId, Instant criadoEm, Instant renovadoEm,
        Instant expiraInatividadeEm, Instant expiraAbsolutaEm, Instant revogadoEm, String motivoRevogacao) { }
