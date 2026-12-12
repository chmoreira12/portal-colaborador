package br.com.portalcolaborador.identidade.inbox;
import org.junit.jupiter.api.Test;
import tools.jackson.databind.json.JsonMapper;
import static org.assertj.core.api.Assertions.*;
class ConteudoCanonicoTest {
    private final JsonMapper json=JsonMapper.builder().build();private final ConteudoCanonico canonical=new ConteudoCanonico();
    private final String payload="""
            {"eventId":"9076b996-a282-4339-a7ad-061845f5d992","eventType":"PESSOA_CADASTRADA","schemaVersion":1,
            "occurredAt":"2026-12-12T12:00:00Z","producer":"colaborador-service","pessoaId":"88482fe6-ec11-40e4-b030-160c2d2d19b5",
            "aggregateVersion":1,"operationId":null,"data":{"papel":"GERENTE","emailCorporativo":"p@empresa.example.com","situacao":"ATIVO"}}
            """;
    @Test void shouldIgnoreTextualOrderAndCompatibleUnknownFieldsWithoutIgnoringKnownChanges() {
        var original=json.readValue(payload,EventoCadastro.class);
        var node=(tools.jackson.databind.node.ObjectNode)json.readTree(payload);node.put("optionalFuture",true);
        ((tools.jackson.databind.node.ObjectNode)node.get("data")).put("optionalFuture","discarded");
        var reordered=json.createObjectNode();node.properties().stream().sorted(java.util.Map.Entry.<String,tools.jackson.databind.JsonNode>comparingByKey().reversed()).forEach(e->reordered.set(e.getKey(),e.getValue()));
        assertThat(canonical.hash(json.readValue(reordered.toString(),EventoCadastro.class))).isEqualTo(canonical.hash(original)).hasSize(64);
        ((tools.jackson.databind.node.ObjectNode)node.get("data")).put("emailCorporativo","other@empresa.example.com");
        assertThat(canonical.hash(json.readValue(node.toString(),EventoCadastro.class))).isNotEqualTo(canonical.hash(original));
    }
}
