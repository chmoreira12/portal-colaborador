package br.com.portalcolaborador.colaborador.pessoa.dto;

import java.time.LocalDate;
import java.util.UUID;
import br.com.portalcolaborador.colaborador.pessoa.entity.SituacaoPessoa;
import br.com.portalcolaborador.colaborador.pessoa.normalizacao.NormalizacaoPessoa;
import br.com.portalcolaborador.colaborador.pessoa.validation.TelefoneValido;
import jakarta.validation.constraints.*;
import org.hibernate.validator.constraints.br.CPF;

/** Contrato interno; não substitui o futuro PessoaUpdateRequest HTTP completo. */
public record GerenteDadosNaoSensiveisRequest(
        @NotBlank @Size(max = 150) String nome,
        @NotBlank @Size(max = 100) String cargo,
        UUID setorId,
        @NotNull LocalDate dataAdmissao,
        @TelefoneValido String telefone) {
    public GerenteDadosNaoSensiveisRequest {
        nome = NormalizacaoPessoa.texto(nome);
        cargo = NormalizacaoPessoa.texto(cargo);
        telefone = NormalizacaoPessoa.telefone(telefone);
    }
}
