package br.com.portalcolaborador.colaborador.outbox;

import com.networknt.schema.*;
import org.springframework.stereotype.Component;
import tools.jackson.databind.json.JsonMapper;

/** Schemas oficiais compilados uma vez; nenhuma resolução HTTP/DNS ou dado de erro exposto. */
@Component
public class ContratoCadastro {
    private static final String ROOT = "classpath:contracts/kafka/";
    private final Schema evento;
    private final Schema email;
    public ContratoCadastro() {
        var registry = SchemaRegistry.withDefaultDialect(SpecificationVersion.DRAFT_2020_12, builder -> builder
                .schemaIdResolvers(ids -> ids.mapPrefix("https://schemas.portalcolaborador.invalid/kafka/", ROOT))
                .resourceLoaders(loaders -> loaders.values(values -> {
                    values.clear();
                    values.add(location -> {
                        var iri = location.toString();
                        if (!iri.equals(ROOT + "pessoa-cadastrada-v1.schema.json")
                                && !iri.equals(ROOT + "pessoa-cadastrada-v1-producer.schema.json")) {
                            throw new IllegalStateException("Referência de schema não autorizada.");
                        }
                        return () -> java.util.Objects.requireNonNull(ContratoCadastro.class.getResourceAsStream(
                                "/" + iri.substring("classpath:".length())));
                    });
                })));
        evento = registry.getSchema(SchemaLocation.of(ROOT + "pessoa-cadastrada-v1-producer.schema.json"));
        email = registry.getSchema(SchemaLocation.of(ROOT + "pessoa-cadastrada-v1.schema.json#/$defs/data/properties/emailCorporativo"));
    }
    public void validarEmail(String valor) {
        if (!email.validate(JsonMapper.builder().build().writeValueAsString(valor), InputFormat.JSON,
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
