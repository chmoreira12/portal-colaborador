package br.com.portalcolaborador.colaborador.pessoa.dto;
import java.util.UUID;
import br.com.portalcolaborador.colaborador.pessoa.entity.SituacaoPessoa;
import jakarta.validation.constraints.Size;
public record PessoaFiltro(@Size(max = 150) String nome, SituacaoPessoa situacao, UUID setorId) {
    public PessoaFiltro { nome = nome == null || nome.trim().isEmpty() ? null : nome.trim(); }
}
