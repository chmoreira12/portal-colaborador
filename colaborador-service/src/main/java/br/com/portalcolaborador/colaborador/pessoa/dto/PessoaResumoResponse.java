package br.com.portalcolaborador.colaborador.pessoa.dto;
import java.util.UUID;
import br.com.portalcolaborador.colaborador.pessoa.entity.PapelPessoa;
import br.com.portalcolaborador.colaborador.pessoa.entity.SituacaoPessoa;
public record PessoaResumoResponse(UUID id, String nome, String emailCorporativo, String matricula,
        String cargo, UUID setorId, SituacaoPessoa situacao, PapelPessoa papel) { }
