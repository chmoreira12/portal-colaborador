package br.com.portalcolaborador.colaborador.pessoa.validation;

import java.lang.annotation.*;
import jakarta.validation.Constraint;
import jakarta.validation.Payload;

@Target({ElementType.FIELD, ElementType.PARAMETER, ElementType.RECORD_COMPONENT})
@Retention(RetentionPolicy.RUNTIME)
@Constraint(validatedBy = TelefoneValidator.class)
public @interface TelefoneValido {
    String message() default "Telefone inválido.";
    Class<?>[] groups() default {};
    Class<? extends Payload>[] payload() default {};
}
