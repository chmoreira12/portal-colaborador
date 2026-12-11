package br.com.portalcolaborador.colaborador.setor.dto;

import br.com.portalcolaborador.colaborador.setor.entity.SituacaoSetor;
import jakarta.validation.Validation;
import jakarta.validation.Validator;
import jakarta.validation.ValidatorFactory;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;

import static org.assertj.core.api.Assertions.assertThat;

class SetorFiltroTest {

    private static ValidatorFactory factory;
    private static Validator validator;

    @BeforeAll
    static void createValidator() {
        factory = Validation.buildDefaultValidatorFactory();
        validator = factory.getValidator();
    }

    @AfterAll
    static void closeValidator() {
        factory.close();
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {" ", "\t", "\n"})
    void shouldTreatEmptyTextAsAbsent(String text) {
        var filtro = new SetorFiltro(text, text, null);
        assertThat(filtro.nome()).isNull();
        assertThat(filtro.sigla()).isNull();
        assertThat(validator.validate(filtro)).isEmpty();
    }

    @Test
    void shouldNormalizeBeforeValidating150CharacterFilterLimit() {
        var filtro = new SetorFiltro(" " + "N".repeat(150) + " ",
                " " + "a".repeat(150) + " ", SituacaoSetor.INATIVO);
        assertThat(filtro.nome()).isEqualTo("N".repeat(150));
        assertThat(filtro.sigla()).isEqualTo("A".repeat(150));
        assertThat(filtro.situacao()).isEqualTo(SituacaoSetor.INATIVO);
        assertThat(validator.validate(filtro)).isEmpty();
    }

    @Test
    void shouldRejectTextBeyondFilterLimit() {
        assertThat(validator.validate(new SetorFiltro("N".repeat(151), "A".repeat(151), null)))
                .extracting(violation -> violation.getPropertyPath().toString())
                .containsExactlyInAnyOrder("nome", "sigla");
    }
}
