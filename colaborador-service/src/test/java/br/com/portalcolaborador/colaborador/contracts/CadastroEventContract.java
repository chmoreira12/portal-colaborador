package br.com.portalcolaborador.colaborador.contracts;
import com.networknt.schema.*;
import java.util.List;

public final class CadastroEventContract {
    private CadastroEventContract() { }
    public static List<com.networknt.schema.Error> validate(String json, boolean producer) {
        var registry = SchemaRegistry.withDefaultDialect(SpecificationVersion.DRAFT_2020_12,
                builder -> builder.schemaIdResolvers(resolvers -> resolvers.mapPrefix(
                        "https://schemas.portalcolaborador.invalid/kafka/", "classpath:contracts/kafka/")));
        var name = producer ? "pessoa-cadastrada-v1-producer.schema.json" : "pessoa-cadastrada-v1.schema.json";
        var schema = registry.getSchema(SchemaLocation.of("classpath:contracts/kafka/" + name));
        return schema.validate(json, InputFormat.JSON,
                context -> context.executionConfig(config -> config.formatAssertionsEnabled(true)));
    }
}
