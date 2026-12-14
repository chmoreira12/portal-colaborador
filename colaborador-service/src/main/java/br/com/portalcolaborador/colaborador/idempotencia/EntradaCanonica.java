package br.com.portalcolaborador.colaborador.idempotencia;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;
import java.util.Map;
import java.util.TreeMap;
import br.com.portalcolaborador.colaborador.pessoa.dto.*;
import br.com.portalcolaborador.colaborador.setor.dto.SetorCreateRequest;
import org.springframework.stereotype.Component;
import tools.jackson.databind.*;
import tools.jackson.databind.node.*;

@Component
public class EntradaCanonica {
    private static final Map<Class<?>, String> ENTRADAS = Map.of(
            SetorCreateRequest.class, "setor.cadastro.v1",
            ColaboradorCreateRequest.class, "colaborador.cadastro.v1",
            GerenteCreateRequest.class, "gerente.cadastro.v1",
            ColaboradorDadosNaoSensiveisRequest.class, "colaborador.atualizacao-nao-sensivel.v1",
            GerenteDadosNaoSensiveisRequest.class, "gerente.atualizacao-nao-sensivel.v1");
    private final ObjectMapper json;
    public EntradaCanonica(ObjectMapper json) { this.json = json; }
    public String hash(Object entrada, Long versaoEsperada) {
        try {return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(bytes(entrada,versaoEsperada)));}
        catch(NoSuchAlgorithmException ex){throw new IllegalStateException("SHA-256 indisponível.",ex);}
    }
    public byte[] bytes(Object entrada,Long versaoEsperada) {
        if (entrada == null || !ENTRADAS.containsKey(entrada.getClass())) {throw new IllegalArgumentException("Entrada de comando não permitida.");}
        var envelope=json.createObjectNode();envelope.put("canonicalizacao",1);envelope.put("contrato",ENTRADAS.get(entrada.getClass()));envelope.set("entrada",json.valueToTree(entrada));
        if(versaoEsperada==null){envelope.putNull("versaoEsperada");}else{envelope.put("versaoEsperada",versaoEsperada);}
        return json.writeValueAsString(ordenar(envelope)).getBytes(StandardCharsets.UTF_8);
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
