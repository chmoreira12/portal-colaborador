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
    public static java.util.List<com.networknt.schema.Error> validarCorpo(String schemaName, String body) throws Exception {
        var json = JsonMapper.builder().build();
        var root = json.createObjectNode();
        root.put("$schema", "https://json-schema.org/draft/2020-12/schema");
        root.put("$ref", "#/components/schemas/" + schemaName);
        root.set("components", carregar().path("components"));
        var schema = com.networknt.schema.SchemaRegistry.withDefaultDialect(com.networknt.schema.SpecificationVersion.DRAFT_2020_12)
                .getSchema(root.toString(), com.networknt.schema.InputFormat.JSON);
        return schema.validate(body, com.networknt.schema.InputFormat.JSON,
                context -> context.executionConfig(config -> config.formatAssertionsEnabled(true)));
    }

}
