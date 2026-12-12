package br.com.portalcolaborador.colaborador.contracts;
import org.junit.jupiter.api.Test;
import static org.assertj.core.api.Assertions.assertThat;
class ContratoRestTest {
    @Test
    void shouldPrepareOnlyTheElevenAuthorizedOperationsAndNoSensitiveUpdatePaths() throws Exception {
        var contract = ContratoRest.carregar();
        assertThat(contract.path("openapi").asText()).startsWith("3.1.");
        int operations = contract.path("paths").valueStream().mapToInt(path -> path.size()).sum();
        assertThat(operations).isEqualTo(11);
        assertThat(contract.path("paths").get("/api/v1/pessoas/me")).isNull();
        assertThat(contract.at("/paths/~1api~1v1~1colaboradores~1{id}/put").isMissingNode()).isTrue();
        assertThat(contract.at("/components/securitySchemes/bearerAuth/scheme").asText()).isEqualTo("bearer");
        assertThat(contract.at("/components/schemas/PessoaResumoResponse/properties/cpf").isMissingNode()).isTrue();
        assertThat(contract.at("/components/schemas/PessoaResumoResponse/properties/telefone").isMissingNode()).isTrue();
    }
}
