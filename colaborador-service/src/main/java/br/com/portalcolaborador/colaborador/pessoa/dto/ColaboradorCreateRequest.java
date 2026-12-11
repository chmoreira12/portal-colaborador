package br.com.portalcolaborador.colaborador.pessoa.dto;

import java.time.LocalDate;
import java.util.UUID;
import br.com.portalcolaborador.colaborador.pessoa.entity.SituacaoPessoa;
import br.com.portalcolaborador.colaborador.pessoa.normalizacao.NormalizacaoPessoa;
import br.com.portalcolaborador.colaborador.pessoa.validation.TelefoneValido;
import jakarta.validation.constraints.*;
import org.hibernate.validator.constraints.br.CPF;

public record ColaboradorCreateRequest(
        @NotBlank @Size(max = 150) String nome,
        @NotBlank @Pattern(regexp = "[0-9]{11}") @CPF String cpf,
        @NotBlank @Email @Size(max = 254) String emailCorporativo,
        @NotBlank @Pattern(regexp = "[A-Z0-9_-]{1,40}") String matricula,
        @NotBlank @Size(max = 100) String cargo,
        @NotNull UUID setorId,
        @NotNull LocalDate dataAdmissao,
        @TelefoneValido String telefone,
        @NotNull SituacaoPessoa situacao) {
    public ColaboradorCreateRequest {
        nome = NormalizacaoPessoa.texto(nome);
        cpf = NormalizacaoPessoa.cpf(cpf);
        emailCorporativo = NormalizacaoPessoa.email(emailCorporativo);
        matricula = NormalizacaoPessoa.matricula(matricula);
        cargo = NormalizacaoPessoa.texto(cargo);
        telefone = NormalizacaoPessoa.telefone(telefone);
    }
}
