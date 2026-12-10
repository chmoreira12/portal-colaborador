package br.com.portalcolaborador.colaborador.setor.dto;

import java.util.UUID;

import br.com.portalcolaborador.colaborador.setor.entity.SituacaoSetor;

public record SetorResumoResponse(UUID id, String nome, String sigla, SituacaoSetor situacao) {
}
