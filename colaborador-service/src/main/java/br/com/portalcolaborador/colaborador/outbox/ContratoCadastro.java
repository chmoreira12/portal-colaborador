package br.com.portalcolaborador.colaborador.outbox;

import com.networknt.schema.*;
import org.springframework.stereotype.Component;
import tools.jackson.databind.json.JsonMapper;

/** Schemas oficiais compilados uma vez; nenhuma resolução HTTP/DNS ou dado de erro exposto. */
@Component
public class ContratoCadastro {
    private static final String ROOT = "classpath:contracts/kafka/";
    private final JsonMapper json = JsonMapper.builder().build();
    private final Schema evento;
    private final Schema email;
    public ContratoCadastro() {
        var registry = SchemaRegistry.withDefaultDialect(SpecificationVersion.DRAFT_2020_12, builder -> builder
                .schemaIdResolvers(ids -> ids.mapPrefix("https://schemas.portalcolaborador.invalid/kafka/", ROOT))
                .schemaLoader(loader -> loader.allow(location -> {
                    var iri = location.toString();
                    return iri.equals(ROOT + "pessoa-cadastrada-v1.schema.json")
                            || iri.equals(ROOT + "pessoa-cadastrada-v1-producer.schema.json")
                            || iri.equals("https://schemas.portalcolaborador.invalid/kafka/pessoa-cadastrada-v1.schema.json")
                            || iri.equals("https://schemas.portalcolaborador.invalid/kafka/pessoa-cadastrada-v1-producer.schema.json")
                            || iri.startsWith("https://json-schema.org/draft/2020-12/");
                    // NetworkNT 3 não busca remotos por padrão. Metaschemas são embarcados pela biblioteca.
                })));
        evento = registry.getSchema(SchemaLocation.of(ROOT + "pessoa-cadastrada-v1-producer.schema.json"));
        email = registry.getSchema(SchemaLocation.of(ROOT + "pessoa-cadastrada-v1.schema.json#/$defs/data/properties/emailCorporativo"));
    }
    public void validarEmail(String valor) {
        if (!email.validate(json.writeValueAsString(valor), InputFormat.JSON,
                context -> context.executionConfig(config -> config.formatAssertionsEnabled(true))).isEmpty()) {
            throw new EmailIncompativelException();
        }
    }
    public void validar(String payload) {
        try {
            if (!evento.validate(payload, InputFormat.JSON,
                    context -> context.executionConfig(config -> config.formatAssertionsEnabled(true))).isEmpty()) {
                throw new EventoInvalidoException();
            }
        } catch (EventoInvalidoException ex) { throw ex; }
        catch (RuntimeException ex) { throw new EventoInvalidoException(); }
    }
}
