package br.com.portalcolaborador.identidade.provisionamento;
import java.util.UUID;
import br.com.portalcolaborador.identidade.EventosTeste;
import br.com.portalcolaborador.identidade.inbox.IntegridadeEventoException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import tools.jackson.databind.json.JsonMapper;
import static org.assertj.core.api.Assertions.*;
class ContratoCadastroTest {
    private final ContratoCadastro contract=new ContratoCadastro();
    private String valid() { return EventosTeste.evento(UUID.randomUUID(),UUID.randomUUID(),"GERENTE","person@empresa.example.com","ATIVO"); }
    @ParameterizedTest
    @CsvSource({"eventId,invalid","pessoaId,invalid","occurredAt,2026-02-30T12:00:00Z","occurredAt,2026-12-12T12:00:00+01:00","producer,other","eventType,OTHER"})
    void shouldAssertFormatsAndEnvelopeWithoutLeakingInput(String field,String value) {
        var baseline=valid();assertThat(contract.validar(baseline)).isNotNull();
        var node=(tools.jackson.databind.node.ObjectNode)JsonMapper.builder().build().readTree(baseline);node.put(field,value);
        assertThatThrownBy(()->contract.validar(node.toString())).isInstanceOf(IntegridadeEventoException.class)
                .hasMessage("Falha de integridade no evento.").hasNoCause();
    }
    @Test void shouldRejectInvalidEmailAndMissingOperationButAcceptCompatibleAdditionalFields() {
        var json=JsonMapper.builder().build();var node=(tools.jackson.databind.node.ObjectNode)json.readTree(valid());
        node.put("optionalFuture",true);((tools.jackson.databind.node.ObjectNode)node.get("data")).put("optionalFuture",true);
        assertThat(contract.validar(node.toString()).data().emailCorporativo()).isEqualTo("person@empresa.example.com");
        ((tools.jackson.databind.node.ObjectNode)node.get("data")).put("emailCorporativo","person@empresa.example");
        var invalidEmail=node.toString();assertThatThrownBy(()->contract.validar(invalidEmail)).isInstanceOf(IntegridadeEventoException.class);
        node=(tools.jackson.databind.node.ObjectNode)json.readTree(valid());node.remove("operationId");var missing=node.toString();
        assertThatThrownBy(()->contract.validar(missing)).isInstanceOf(IntegridadeEventoException.class);
    }
    @Test void shouldRejectAmbiguousDuplicatePropertiesWithoutLeakingOriginalValues() {
        var raw=valid().replace("\"schemaVersion\":1","\"schemaVersion\":1,\"schemaVersion\":1");
        assertThatThrownBy(()->contract.validar(raw)).isInstanceOf(IntegridadeEventoException.class).hasNoCause();
        assertThatThrownBy(()->contract.validar(valid()+"{\"token\":\"private\"}")).isInstanceOf(IntegridadeEventoException.class).hasNoCause();
    }
}
