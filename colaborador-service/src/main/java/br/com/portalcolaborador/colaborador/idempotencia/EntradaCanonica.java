package br.com.portalcolaborador.colaborador.idempotencia;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;
import java.util.Set;
import java.util.TreeMap;
import br.com.portalcolaborador.colaborador.pessoa.dto.*;
import br.com.portalcolaborador.colaborador.setor.dto.SetorCreateRequest;
import org.springframework.stereotype.Component;
import tools.jackson.databind.*;
import tools.jackson.databind.node.*;

@Component
public class EntradaCanonica {
    private static final Set<Class<?>> ENTRADAS = Set.of(SetorCreateRequest.class, ColaboradorCreateRequest.class,
            GerenteCreateRequest.class, ColaboradorDadosNaoSensiveisRequest.class, GerenteDadosNaoSensiveisRequest.class);
    private final ObjectMapper json;
    public EntradaCanonica(ObjectMapper json) { this.json = json; }
    public String hash(Object entrada, Long versaoEsperada) {
        if (entrada == null || !ENTRADAS.contains(entrada.getClass())) { throw new IllegalArgumentException("Entrada de comando não permitida."); }
        var envelope = json.createObjectNode();
        envelope.put("canonicalizacao", 1);
        envelope.set("entrada", json.valueToTree(entrada));
        if (versaoEsperada == null) { envelope.putNull("versaoEsperada"); } else { envelope.put("versaoEsperada", versaoEsperada); }
        try {
            var bytes = json.writeValueAsString(ordenar(envelope)).getBytes(StandardCharsets.UTF_8);
            return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(bytes));
        } catch (NoSuchAlgorithmException exception) { throw new IllegalStateException("SHA-256 indisponível.", exception); }
    }
    private JsonNode ordenar(JsonNode node) {
        if (node.isObject()) {
            var fields = new TreeMap<String, JsonNode>();
            node.properties().forEach(entry -> fields.put(entry.getKey(), entry.getValue()));
            var result = json.createObjectNode();
            fields.forEach((key, value) -> result.set(key, ordenar(value)));
            return result;
        }
        if (node.isArray()) {
            var result = json.createArrayNode();
            node.forEach(value -> result.add(ordenar(value)));
            return result;
        }
        return node;
    }
}
