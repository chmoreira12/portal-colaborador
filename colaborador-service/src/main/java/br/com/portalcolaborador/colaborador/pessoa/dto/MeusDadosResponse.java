package br.com.portalcolaborador.colaborador.pessoa.dto;

import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;
import br.com.portalcolaborador.colaborador.pessoa.entity.PapelPessoa;
import br.com.portalcolaborador.colaborador.pessoa.entity.SituacaoPessoa;

/** Representação exclusivamente cadastral do titular autenticado. */
public record MeusDadosResponse(UUID id, String nome, String cpf, String emailCorporativo,
        String matricula, String cargo, UUID setorId, LocalDate dataAdmissao, String telefone,
        SituacaoPessoa situacao, PapelPessoa papel, Instant criadoEm, Long versao) {

    public static MeusDadosResponse de(PessoaResponse pessoa) {
        return new MeusDadosResponse(pessoa.id(), pessoa.nome(), pessoa.cpf(), pessoa.emailCorporativo(),
                pessoa.matricula(), pessoa.cargo(), pessoa.setorId(), pessoa.dataAdmissao(), pessoa.telefone(),
                pessoa.situacao(), pessoa.papel(), pessoa.criadoEm(), pessoa.versao());
    }
}
