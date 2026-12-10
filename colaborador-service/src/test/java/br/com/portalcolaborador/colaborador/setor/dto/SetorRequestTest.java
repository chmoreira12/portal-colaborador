package br.com.portalcolaborador.colaborador.setor.dto;

import br.com.portalcolaborador.colaborador.setor.entity.SituacaoSetor;
import jakarta.validation.Validation;
import jakarta.validation.Validator;
import jakarta.validation.ValidatorFactory;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;

import static org.assertj.core.api.Assertions.assertThat;

class SetorRequestTest {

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

    @Test
    void shouldNormalizeCreateBeforeValidatingContractLimits() {
        var request = new SetorCreateRequest(" " + "Á".repeat(150) + " ",
                " " + "a".repeat(20) + " ", " " + "D".repeat(500) + " ", SituacaoSetor.ATIVO);

        assertThat(request.nome()).isEqualTo("Á".repeat(150));
        assertThat(request.sigla()).isEqualTo("A".repeat(20));
        assertThat(request.descricao()).isEqualTo("D".repeat(500));
        assertThat(validator.validate(request)).isEmpty();
    }

    @Test
    void shouldNormalizeUpdateBeforeValidatingContractLimits() {
        var request = new SetorUpdateRequest(" " + "N".repeat(150) + " ",
                " " + "b".repeat(20) + " ", " " + "D".repeat(500) + " ");

        assertThat(request.nome()).isEqualTo("N".repeat(150));
        assertThat(request.sigla()).isEqualTo("B".repeat(20));
        assertThat(request.descricao()).isEqualTo("D".repeat(500));
        assertThat(validator.validate(request)).isEmpty();
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {" ", "\t", "\n"})
    void shouldRejectMissingNomeAndSigla(String missing) {
        assertInvalidProperty(new SetorCreateRequest(missing, "TI", null, SituacaoSetor.ATIVO), "nome");
        assertInvalidProperty(new SetorUpdateRequest(missing, "TI", null), "nome");
        assertInvalidProperty(new SetorCreateRequest("Nome", missing, null, SituacaoSetor.ATIVO), "sigla");
        assertInvalidProperty(new SetorUpdateRequest("Nome", missing, null), "sigla");
    }

    @Test
    void shouldRejectValuesBeyondContractLimits() {
        assertInvalidProperty(new SetorCreateRequest("N".repeat(151), "TI", null, SituacaoSetor.ATIVO), "nome");
        assertInvalidProperty(new SetorUpdateRequest("N".repeat(151), "TI", null), "nome");
        assertInvalidProperty(new SetorCreateRequest("Nome", "A".repeat(21), null, SituacaoSetor.ATIVO), "sigla");
        assertInvalidProperty(new SetorUpdateRequest("Nome", "A".repeat(21), null), "sigla");
        assertInvalidProperty(new SetorCreateRequest("Nome", "TI", "D".repeat(501), SituacaoSetor.ATIVO), "descricao");
        assertInvalidProperty(new SetorUpdateRequest("Nome", "TI", "D".repeat(501)), "descricao");
    }

    @ParameterizedTest
    @ValueSource(strings = {"TI!", "TÍ", "TI X"})
    void shouldRejectNonContractualSiglas(String sigla) {
        assertInvalidProperty(new SetorCreateRequest("Nome", sigla, null, SituacaoSetor.ATIVO), "sigla");
        assertInvalidProperty(new SetorUpdateRequest("Nome", sigla, null), "sigla");
    }

    @Test
    void shouldAcceptMinimumLengthsAndAsciiSiglaWithDigitsHyphenAndUnderscore() {
        assertThat(validator.validate(new SetorCreateRequest("N", "a", null, SituacaoSetor.ATIVO))).isEmpty();
        var request = new SetorUpdateRequest("Nome", " ti-01_ ", null);
        assertThat(request.sigla()).isEqualTo("TI-01_");
        assertThat(validator.validate(request)).isEmpty();
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {" ", "\t"})
    void shouldNormalizeOptionalDescriptionToNull(String descricao) {
        var create = new SetorCreateRequest("Nome", "TI", descricao, SituacaoSetor.ATIVO);
        var update = new SetorUpdateRequest("Nome", "TI", descricao);

        assertThat(create.descricao()).isNull();
        assertThat(update.descricao()).isNull();
        assertThat(validator.validate(create)).isEmpty();
        assertThat(validator.validate(update)).isEmpty();
    }

    @Test
    void shouldRequireSituacaoForCreationAndDedicatedChange() {
        assertInvalidProperty(new SetorCreateRequest("Nome", "TI", null, null), "situacao");
        assertInvalidProperty(new SituacaoRequest(null), "situacao");
    }

    @ParameterizedTest
    @EnumSource(SituacaoSetor.class)
    void shouldAcceptBothSituacoes(SituacaoSetor situacao) {
        assertThat(validator.validate(new SetorCreateRequest("Nome", "TI", null, situacao))).isEmpty();
        assertThat(validator.validate(new SituacaoRequest(situacao))).isEmpty();
    }

    private void assertInvalidProperty(Object request, String property) {
        assertThat(validator.validate(request))
                .extracting(violation -> violation.getPropertyPath().toString()).contains(property);
    }
}
