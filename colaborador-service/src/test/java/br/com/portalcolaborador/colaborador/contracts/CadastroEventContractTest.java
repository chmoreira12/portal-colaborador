package br.com.portalcolaborador.colaborador.contracts;
import java.nio.charset.StandardCharsets;
import tools.jackson.databind.json.JsonMapper;
import tools.jackson.databind.node.ObjectNode;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import static org.assertj.core.api.Assertions.*;

class CadastroEventContractTest {
    private final JsonMapper json = JsonMapper.builder().build();
    private ObjectNode example() throws Exception {
        try (var stream = getClass().getResourceAsStream("/contracts/kafka/pessoa-cadastrada-v1.example.json")) {
            return (ObjectNode) json.readTree(new String(java.util.Objects.requireNonNull(stream).readAllBytes(), StandardCharsets.UTF_8));
        }
    }
    @Test
    void shouldAcceptExampleAndOptionalConsumerFieldsButRejectExtraProducerData() throws Exception {
        var event = example();
        assertThat(CadastroEventContract.validate(event.toString(), true)).isEmpty();
        event.put("optionalFuture", true);
        ((ObjectNode) event.get("data")).put("optionalFuture", true);
        assertThat(CadastroEventContract.validate(event.toString(), false)).isEmpty();
        assertThat(CadastroEventContract.validate(event.toString(), true)).isNotEmpty();
        var personal = example();
        ((ObjectNode) personal.get("data")).put("cpf", "52998224725");
        assertThat(CadastroEventContract.validate(personal.toString(), true)).isNotEmpty();
    }
    @ParameterizedTest
    @CsvSource({"eventId,invalid", "pessoaId,not-a-uuid", "occurredAt,2026-02-30T12:00:00Z",
            "occurredAt,2026-12-11T12:00:00+01:00", "eventType,PESSOA_EMAIL_ALTERADO", "producer,other"})
    void shouldAssertFormatsAndConstants(String field, String invalid) throws Exception {
        var event = example();event.put(field, invalid);
        assertThat(CadastroEventContract.validate(event.toString(), true)).isNotEmpty();
    }
    @Test
    void shouldRejectMissingFieldsWrongVersionsAndInvalidSnapshot() throws Exception {
        var missing = example();missing.remove("operationId");
        assertThat(CadastroEventContract.validate(missing.toString(), true)).isNotEmpty();
        var version = example();version.put("aggregateVersion", 2);
        assertThat(CadastroEventContract.validate(version.toString(), true)).isNotEmpty();
        var invalid = example();((ObjectNode) invalid.get("data")).put("emailCorporativo", "invalid");
        assertThat(CadastroEventContract.validate(invalid.toString(), true)).isNotEmpty();
    }
}
