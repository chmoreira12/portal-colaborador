package br.com.portalcolaborador.colaborador.contracts;
import java.nio.charset.StandardCharsets;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;
public final class ContratoRest {
    private ContratoRest() { }
    public static JsonNode carregar() throws Exception {
        try (var stream = ContratoRest.class.getResourceAsStream("/contracts/colaborador-v1.openapi.json")) {
            return JsonMapper.builder().build().readTree(new String(java.util.Objects.requireNonNull(stream).readAllBytes(), StandardCharsets.UTF_8));
        }
    }
}
