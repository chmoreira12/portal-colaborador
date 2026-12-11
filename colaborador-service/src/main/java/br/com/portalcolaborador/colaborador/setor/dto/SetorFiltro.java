package br.com.portalcolaborador.colaborador.setor.dto;

import br.com.portalcolaborador.colaborador.setor.entity.SituacaoSetor;
import br.com.portalcolaborador.colaborador.setor.normalizacao.NormalizacaoSetor;
import jakarta.validation.constraints.Size;

public record SetorFiltro(@Size(max = 150) String nome, @Size(max = 150) String sigla, SituacaoSetor situacao) {

    public SetorFiltro {
        nome = NormalizacaoSetor.nome(nome);
        sigla = NormalizacaoSetor.sigla(sigla);
        nome = nome == null || nome.isEmpty() ? null : nome;
        sigla = sigla == null || sigla.isEmpty() ? null : sigla;
    }
}
