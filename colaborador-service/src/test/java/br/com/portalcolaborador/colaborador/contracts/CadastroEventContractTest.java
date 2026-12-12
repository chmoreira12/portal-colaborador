package br.com.portalcolaborador.colaborador.contracts;

import java.nio.charset.StandardCharsets;
import java.util.List;
import com.networknt.schema.Error;
import jakarta.validation.Validation;
import jakarta.validation.constraints.Email;
import tools.jackson.databind.json.JsonMapper;
import tools.jackson.databind.node.ObjectNode;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import static org.assertj.core.api.Assertions.assertThat;

class CadastroEventContractTest {
    private final JsonMapper json = JsonMapper.builder().build();
    private record Endereco(@Email String email) { }

    private ObjectNode example() throws Exception {
        try (var stream = getClass().getResourceAsStream("/contracts/kafka/pessoa-cadastrada-v1.example.json")) {
            var event = (ObjectNode) json.readTree(new String(java.util.Objects.requireNonNull(stream).readAllBytes(), StandardCharsets.UTF_8));
            // Todo caso negativo deve alterar uma fixture inicialmente válida, inclusive no perfil estrito.
            assertThat(CadastroEventContract.validate(event.toString(), true)).as("fixture base do contrato").isEmpty();
            return event;
        }
    }

    @Test
    void shouldAcceptExampleAndOptionalConsumerFieldsButRejectExtraProducerData() throws Exception {
        var event = example();
        event.put("optionalFuture", true);
        ((ObjectNode) event.get("data")).put("optionalFuture", true);
        assertThat(CadastroEventContract.validate(event.toString(), false)).isEmpty();
        assertThat(CadastroEventContract.validate(event.toString(), true)).extracting(Error::getKeyword)
                .containsOnly("unevaluatedProperties");
        var personal = example();
        ((ObjectNode) personal.get("data")).put("cpf", "52998224725");
        assertThat(CadastroEventContract.validate(personal.toString(), true)).extracting(Error::getKeyword)
                .containsOnly("unevaluatedProperties");
    }

    @Test
    void shouldAcceptDocumentationEmailInBothValidationLayers() throws Exception {
        var event = example();
        var email = event.path("data").path("emailCorporativo").asText();
        assertThat(email).isEqualTo("colaborador@empresa.example.com");
        try (var factory = Validation.buildDefaultValidatorFactory()) {
            assertThat(factory.getValidator().validate(new Endereco(email))).isEmpty();
        }
        assertThat(CadastroEventContract.validate(event.toString(), false)).isEmpty();
    }

    @Test
    void shouldRejectIncompatibleEmailAtRuntimeWithoutWeakeningSchema() throws Exception {
        // Diagnóstico da divergência atual, não regra de negócio para rejeitar TLD reservado.
        var email = "colaborador@empresa.example";
        var request = new br.com.portalcolaborador.colaborador.pessoa.dto.GerenteCreateRequest("Pessoa", "52998224725", email,
                "GAP_001", "Cargo", null, java.time.LocalDate.of(2026,1,15), null,
                br.com.portalcolaborador.colaborador.pessoa.entity.SituacaoPessoa.ATIVO);
        try (var factory = Validation.buildDefaultValidatorFactory()) {
            assertThat(factory.getValidator().validate(request)).isEmpty();
        }
        var domains = new br.com.portalcolaborador.colaborador.pessoa.config.DominiosCorporativos();
        domains.setDominiosPermitidos(java.util.List.of("empresa.example"));
        assertThat(domains.permite(email)).isTrue();
        var event = example();
        ((ObjectNode) event.get("data")).put("emailCorporativo",email);
        assertExpectedFailure(event,"format",email);
        org.assertj.core.api.Assertions.assertThatThrownBy(() -> new br.com.portalcolaborador.colaborador.outbox.ContratoCadastro().validarEmail(email))
                .isInstanceOf(br.com.portalcolaborador.colaborador.outbox.EmailIncompativelException.class);
    }

    @ParameterizedTest
    @CsvSource({"eventId,invalid,format", "pessoaId,not-a-uuid,format", "occurredAt,2026-02-30T12:00:00Z,format",
            "occurredAt,2026-12-11T12:00:00+01:00,pattern", "eventType,PESSOA_EMAIL_ALTERADO,const", "producer,other,const"})
    void shouldAssertFormatsAndConstants(String field, String invalid, String keyword) throws Exception {
        var event = example();
        event.put(field, invalid);
        assertExpectedFailure(event, keyword, invalid);
    }

    @Test
    void shouldRejectMissingFieldsWrongVersionsAndInvalidSnapshot() throws Exception {
        var missing = example();
        missing.remove("operationId");
        assertThat(CadastroEventContract.validate(missing.toString(), false)).extracting(Error::getKeyword).contains("required");
        assertThat(CadastroEventContract.validate(missing.toString(), true)).extracting(Error::getKeyword).contains("required");
        var version = example();
        version.put("aggregateVersion", 2);
        assertExpectedFailure(version, "const", "2");
        var invalid = example();
        // Passa pelo pattern simples do schema, mas deve falhar especificamente em format: email.
        var email = "colaborador@empresa..example.com";
        ((ObjectNode) invalid.get("data")).put("emailCorporativo", email);
        assertExpectedFailure(invalid, "format", email);
    }

    private void assertExpectedFailure(ObjectNode event, String keyword, String value) {
        // Verifica primeiro a regra no contrato base, sem confundir falha de formato com erros derivados do fechamento.
        List<Error> errors = CadastroEventContract.validate(event.toString(), false);
        assertThat(errors).anySatisfy(error -> {
            assertThat(error.getKeyword()).isEqualTo(keyword);
            assertThat(error.getInstanceNode().asText()).isEqualTo(value);
        });
        assertThat(CadastroEventContract.validate(event.toString(), true)).extracting(Error::getKeyword).contains(keyword);
    }
}
