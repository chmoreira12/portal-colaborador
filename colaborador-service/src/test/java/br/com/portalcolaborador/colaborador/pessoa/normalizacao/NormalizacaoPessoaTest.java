package br.com.portalcolaborador.colaborador.pessoa.normalizacao;

import java.util.List;
import br.com.portalcolaborador.colaborador.pessoa.config.DominiosCorporativos;
import jakarta.validation.Validation;
import org.hibernate.validator.constraints.br.CPF;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import static org.assertj.core.api.Assertions.assertThat;

class NormalizacaoPessoaTest {
    private record Documento(@CPF String cpf) { }

    @Test
    void shouldNormalizeWithoutLosingZerosAccentsOrCaseOfNames() {
        assertThat(NormalizacaoPessoa.texto("  João Ávila  ")).isEqualTo("João Ávila");
        assertThat(NormalizacaoPessoa.email(" A@EMPRESA.EXAMPLE.COM ")).isEqualTo("a@empresa.example.com");
        assertThat(NormalizacaoPessoa.matricula(" 0001-a_ ")).isEqualTo("0001-A_");
        assertThat(NormalizacaoPessoa.cpf("529.982.247-25")).isEqualTo("52998224725");
        assertThat(NormalizacaoPessoa.cpf("52998224725")).isEqualTo("52998224725");
        assertThat(NormalizacaoPessoa.cpf("529..982247-25")).isEqualTo("529..982247-25");
        assertThat(NormalizacaoPessoa.texto(null)).isNull();
        assertThat(NormalizacaoPessoa.email(null)).isNull();
        assertThat(NormalizacaoPessoa.matricula(null)).isNull();
        assertThat(NormalizacaoPessoa.cpf(null)).isNull();
    }

    @ParameterizedTest
    @ValueSource(strings = {"11111111111", "00000000000", "52998224724", "12345678900"})
    void shouldRejectInvalidCpfCheckDigitsAndRepeatedSequences(String cpf) {
        try (var factory = Validation.buildDefaultValidatorFactory()) {
            assertThat(factory.getValidator().validate(new Documento(cpf))).isNotEmpty();
            assertThat(factory.getValidator().validate(new Documento("52998224725"))).isEmpty();
        }
    }

    @ParameterizedTest
    @ValueSource(strings = {"11987654321", "+5511987654321", "1132345678", "+442079460018"})
    void shouldNormalizeValidBrazilianAndInternationalNumbers(String number) {
        var normalized = NormalizacaoPessoa.telefone(number);
        assertThat(normalized).startsWith("+");
        assertThat(NormalizacaoPessoa.telefoneValido(normalized)).isTrue();
        assertThat(NormalizacaoPessoa.telefone(normalized)).isEqualTo(normalized);
    }

    @ParameterizedTest
    @ValueSource(strings = {"123", "11111111111", "+00000000000", "abc11987654321", "+5511987654321x123"})
    void shouldKeepInvalidInputForBeanValidationWithoutSilentlyRepairingIt(String number) {
        assertThat(NormalizacaoPessoa.telefone(number)).isEqualTo(number);
        assertThat(NormalizacaoPessoa.telefoneValido(number)).isFalse();
    }

    @Test
    void shouldNormalizeOptionalBlankPhoneAndFailClosedForCorporateDomains() {
        assertThat(NormalizacaoPessoa.telefone("  ")).isNull();
        assertThat(NormalizacaoPessoa.telefone(null)).isNull();
        var domains = new DominiosCorporativos();
        assertThat(domains.permite("a@empresa.example.com")).isFalse();
        domains.setDominiosPermitidos(List.of(" EMPRESA.EXAMPLE.COM "));
        assertThat(domains.permite("a@empresa.example.com")).isTrue();
        assertThat(domains.permite("a@sub.empresa.example.com")).isFalse();
        assertThat(domains.permite("a@outraempresa.example.com")).isFalse();
        assertThat(domains.permite("a@empresa.example.com.attacker.invalid")).isFalse();
    }
}
