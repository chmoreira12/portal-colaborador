package br.com.portalcolaborador.colaborador.pessoa.validation;

import br.com.portalcolaborador.colaborador.pessoa.normalizacao.NormalizacaoPessoa;
import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;

public class TelefoneValidator implements ConstraintValidator<TelefoneValido, String> {
    @Override
    public boolean isValid(String value, ConstraintValidatorContext context) {
        return NormalizacaoPessoa.telefoneValido(value);
    }
}
