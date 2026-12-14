package br.com.portalcolaborador.colaborador.outbox;
import org.junit.jupiter.api.Test;
import static org.assertj.core.api.Assertions.*;
class ContratoCadastroTest {
    private final ContratoCadastro contrato = new ContratoCadastro();
    @Test void shouldReusePackagedSchemaAndAcceptOfficialExample() throws Exception {
        try (var input = getClass().getResourceAsStream("/contracts/kafka/pessoa-cadastrada-v1.example.json")) {
            var payload = new String(java.util.Objects.requireNonNull(input).readAllBytes(), java.nio.charset.StandardCharsets.UTF_8);
            assertThatCode(() -> { contrato.validar(payload); contrato.validar(payload); }).doesNotThrowAnyException();
        }
        assertThatCode(() -> contrato.validarEmail("cadastro@empresa.example.com")).doesNotThrowAnyException();
    }
    @Test void shouldSanitizeInvalidEmailAndKeepStructuralFailuresInternal() {
        assertThatThrownBy(() -> contrato.validarEmail("cadastro@empresa.example")).isInstanceOf(EmailIncompativelException.class)
                .hasMessageNotContaining("cadastro@");
        assertThatThrownBy(() -> contrato.validar("{}")).isInstanceOf(EventoInvalidoException.class);
        assertThatThrownBy(() -> contrato.validar("not-json")).isInstanceOf(EventoInvalidoException.class);
    }
}
