package br.com.portalcolaborador.identidade.quarentena;

import java.nio.charset.StandardCharsets;
import java.util.*;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;
import br.com.portalcolaborador.identidade.kafka.FalhaConsumo;

/** Não retém headers nem campos desconhecidos em material de recuperação. */
public final class MaterialEvento {
    public static final int MAX_BYTES=65536;
    private static final JsonMapper JSON=JsonMapper.builder().enable(tools.jackson.core.StreamReadFeature.STRICT_DUPLICATE_DETECTION)
        .enable(tools.jackson.databind.DeserializationFeature.FAIL_ON_TRAILING_TOKENS).build();
    private static final Set<String> ENVELOPE=Set.of("eventId","eventType","schemaVersion","occurredAt","producer","pessoaId","aggregateVersion","operationId","data");
    private MaterialEvento() { }
    public static UUID uuid(String value) {
        return value!=null && value.matches("(?i)[0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12}")?UUID.fromString(value):null;
    }
    public static UUID pessoa(String key,String payload) {
        var person=uuid(key);
        if(person==null) { throw new FalhaConsumo(FalhaConsumo.Tipo.SUSPENSA,"CHAVE_INVALIDA"); }
        var tree=tree(payload);
        var claimed=tree==null?null:fieldUuid(tree,"pessoaId");
        if(claimed!=null && !claimed.equals(person)) { throw new FalhaConsumo(FalhaConsumo.Tipo.SUSPENSA,"IDENTIDADE_AMBIGUA"); }
        return person;
    }
    private static UUID fieldUuid(JsonNode tree,String name) {
        var value=tree.path(name);return value.isString()?uuid(value.asString()):null;
    }
    private static JsonNode tree(String raw) {
        if(raw==null || raw.getBytes(StandardCharsets.UTF_8).length>MAX_BYTES) { return null; }
        try { return JSON.readTree(raw); } catch(RuntimeException ex) { return null; }
    }
    public static UUID eventId(String raw) { var tree=tree(raw);return tree==null?null:fieldUuid(tree,"eventId"); }
    public static Long versao(String raw) { var tree=tree(raw);if(tree==null || !tree.path("aggregateVersion").isIntegralNumber()) { return null; }
        long v=tree.path("aggregateVersion").asLong();return v>0?v:null; }
    public static String preservar(String raw) {
        try { return preservarSeguro(raw); } catch(RuntimeException ex) { return null; }
    }
    private static String preservarSeguro(String raw) {
        var root=tree(raw);if(root==null || !root.isObject()) { return null; }
        for(var name:root.propertyNames()) { if(!ENVELOPE.contains(name)) { return null; } }
        var data=root.path("data");if(!data.isObject()) { return null; }
        for(var name:data.propertyNames()) { if(!Set.of("papel","emailCorporativo","situacao").contains(name)) { return null; } }
        if(uuid(root.path("eventId").asString())==null || uuid(root.path("pessoaId").asString())==null
                || !"PESSOA_CADASTRADA".equals(root.path("eventType").asString())
                || !"colaborador-service".equals(root.path("producer").asString())
                || !root.path("operationId").isNull()
                || !root.path("schemaVersion").isIntegralNumber() || !root.path("aggregateVersion").isIntegralNumber()
                || !root.path("occurredAt").asString().matches("[0-9TZ:.+-]{20,40}")
                || !Set.of("GERENTE","COLABORADOR").contains(data.path("papel").asString())
                || !Set.of("ATIVO","INATIVO").contains(data.path("situacao").asString())) { return null; }
        var email=data.path("emailCorporativo").asString();
        if(email==null || email.length()>254 || !email.matches("[a-z0-9.!#$%&'*+/=?^_`{|}~-]+@[a-z0-9.-]+")) { return null; }
        return raw;
    }
}
