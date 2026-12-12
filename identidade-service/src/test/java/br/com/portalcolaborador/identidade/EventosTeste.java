package br.com.portalcolaborador.identidade;
import java.util.UUID;
import tools.jackson.databind.json.JsonMapper;
public final class EventosTeste {
    private EventosTeste() { }
    public static String evento(UUID id,UUID pessoa,String papel,String email,String situacao) {
        var root=JsonMapper.builder().build().createObjectNode();root.put("eventId",id.toString());root.put("eventType","PESSOA_CADASTRADA");
        root.put("schemaVersion",1);root.put("occurredAt","2026-12-12T12:00:00Z");root.put("producer","colaborador-service");
        root.put("pessoaId",pessoa.toString());root.put("aggregateVersion",1);root.putNull("operationId");var data=root.putObject("data");
        data.put("papel",papel);data.put("emailCorporativo",email);data.put("situacao",situacao);return root.toString();
    }
}
