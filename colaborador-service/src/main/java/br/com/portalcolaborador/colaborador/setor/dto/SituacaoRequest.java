package br.com.portalcolaborador.colaborador.setor.dto;

import br.com.portalcolaborador.colaborador.setor.entity.SituacaoSetor;
import jakarta.validation.constraints.NotNull;

public record SituacaoRequest(@NotNull SituacaoSetor situacao) {
}
