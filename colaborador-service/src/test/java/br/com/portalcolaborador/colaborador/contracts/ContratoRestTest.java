package br.com.portalcolaborador.colaborador.contracts;
import org.junit.jupiter.api.Test;
import static org.assertj.core.api.Assertions.assertThat;
class ContratoRestTest {
    @Test
    void shouldPrepareOnlyTheTwelveAuthorizedOperationsAndNoSensitiveUpdatePaths() throws Exception {
        var contract = ContratoRest.carregar();
        assertThat(contract.path("openapi").asText()).startsWith("3.1.");
        int operations = contract.path("paths").valueStream().mapToInt(path -> path.size()).sum();
        assertThat(operations).isEqualTo(12);
        var meusDados = contract.path("paths").path("/api/v1/pessoas/me");
        assertThat(meusDados.size()).isEqualTo(1);
        assertThat(meusDados.path("get").path("parameters").size()).isZero();
        assertThat(meusDados.path("get").path("responses").path("200").path("content")
                .path("application/json").path("schema").path("$ref").asText())
                .isEqualTo("#/components/schemas/MeusDadosResponse");
        assertThat(contract.at("/components/schemas/MeusDadosResponse/properties"))
                .isEqualTo(contract.at("/components/schemas/PessoaResponse/properties"));
        assertThat(contract.at("/paths/~1api~1v1~1colaboradores~1{id}/put").isMissingNode()).isTrue();
        assertThat(contract.at("/components/securitySchemes/bearerAuth/scheme").asText()).isEqualTo("bearer");
        assertThat(contract.at("/components/schemas/PessoaResumoResponse/properties/cpf").isMissingNode()).isTrue();
        assertThat(contract.at("/components/schemas/PessoaResumoResponse/properties/telefone").isMissingNode()).isTrue();
    }
}
