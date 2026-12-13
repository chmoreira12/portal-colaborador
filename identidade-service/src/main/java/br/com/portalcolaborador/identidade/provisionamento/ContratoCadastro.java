package br.com.portalcolaborador.identidade.provisionamento;
import com.networknt.schema.*;
import org.springframework.stereotype.Component;
import tools.jackson.databind.json.JsonMapper;
import br.com.portalcolaborador.identidade.inbox.*;
@Component
public class ContratoCadastro {
    private final Schema schema;
    private final JsonMapper json=JsonMapper.builder().enable(tools.jackson.core.StreamReadFeature.STRICT_DUPLICATE_DETECTION)
        .enable(tools.jackson.databind.DeserializationFeature.FAIL_ON_TRAILING_TOKENS).build();
    public ContratoCadastro() {
        String root="classpath:contracts/kafka/pessoa-cadastrada-v1.schema.json";
        var registry=SchemaRegistry.withDefaultDialect(SpecificationVersion.DRAFT_2020_12,builder->builder
                .schemaIdResolvers(ids->ids.mapPrefix("https://schemas.portalcolaborador.invalid/kafka/","classpath:contracts/kafka/"))
                .schemaLoader(loader->loader.allow(iri->iri.toString().equals(root)
                        || iri.toString().equals("https://schemas.portalcolaborador.invalid/kafka/pessoa-cadastrada-v1.schema.json")
                        || iri.toString().startsWith("https://json-schema.org/draft/2020-12/"))));
        schema=registry.getSchema(SchemaLocation.of(root));
    }
    public EventoCadastro validar(String payload) {
        try {
            if(payload==null || !schema.validate(payload,InputFormat.JSON,
                    context->context.executionConfig(config->config.formatAssertionsEnabled(true))).isEmpty()) {
                throw new IntegridadeEventoException(IntegridadeEventoException.Motivo.CONTRATO_INVALIDO);
            }
            return json.readValue(payload,EventoCadastro.class);
        } catch(RuntimeException ex) { throw new IntegridadeEventoException(IntegridadeEventoException.Motivo.CONTRATO_INVALIDO); }
    }
}
