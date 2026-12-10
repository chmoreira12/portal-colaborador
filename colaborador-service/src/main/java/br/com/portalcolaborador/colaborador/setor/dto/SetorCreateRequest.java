package br.com.portalcolaborador.colaborador.setor.dto;

import br.com.portalcolaborador.colaborador.setor.entity.SituacaoSetor;
import br.com.portalcolaborador.colaborador.setor.normalizacao.NormalizacaoSetor;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record SetorCreateRequest(
        @NotBlank @Size(max = 150) String nome,
        @NotBlank @Pattern(regexp = "[A-Z0-9_-]{1,20}") String sigla,
        @Size(max = 500) String descricao,
        @NotNull SituacaoSetor situacao) {

    public SetorCreateRequest {
        nome = NormalizacaoSetor.nome(nome);
        sigla = NormalizacaoSetor.sigla(sigla);
        descricao = NormalizacaoSetor.descricao(descricao);
    }
}
