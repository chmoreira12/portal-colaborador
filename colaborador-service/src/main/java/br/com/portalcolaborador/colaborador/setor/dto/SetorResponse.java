package br.com.portalcolaborador.colaborador.setor.dto;

import java.time.Instant;
import java.util.UUID;

import br.com.portalcolaborador.colaborador.setor.entity.SituacaoSetor;

public record SetorResponse(UUID id, String nome, String sigla, String descricao,
        SituacaoSetor situacao, Instant criadoEm, Long versao) {
}
