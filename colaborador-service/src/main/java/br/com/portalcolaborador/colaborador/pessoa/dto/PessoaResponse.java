package br.com.portalcolaborador.colaborador.pessoa.dto;
import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;
import br.com.portalcolaborador.colaborador.pessoa.entity.PapelPessoa;
import br.com.portalcolaborador.colaborador.pessoa.entity.SituacaoPessoa;
public record PessoaResponse(UUID id, String nome, String cpf, String emailCorporativo,
        String matricula, String cargo, UUID setorId, LocalDate dataAdmissao, String telefone,
        SituacaoPessoa situacao, PapelPessoa papel, Instant criadoEm, Long versao) { }
