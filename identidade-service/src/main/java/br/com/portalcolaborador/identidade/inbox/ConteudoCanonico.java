package br.com.portalcolaborador.identidade.inbox;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;
import org.springframework.stereotype.Component;
import tools.jackson.databind.json.JsonMapper;
@Component
public class ConteudoCanonico {
    private final JsonMapper json=JsonMapper.builder().build();
    public String hash(EventoCadastro e) {
        // Ordem fixa dos campos conhecidos; UUID/Instant tipados e null explícito. Não é RFC8785 genérica.
        var root=json.createObjectNode();root.put("canonicalization",1);root.put("eventId",e.eventId().toString());
        root.put("eventType",e.eventType());root.put("schemaVersion",e.schemaVersion());root.put("occurredAt",e.occurredAt().toString());
        root.put("producer",e.producer());root.put("pessoaId",e.pessoaId().toString());root.put("aggregateVersion",e.aggregateVersion());
        root.putNull("operationId");var data=root.putObject("data");data.put("papel",e.data().papel().name());
        data.put("emailCorporativo",e.data().emailCorporativo());data.put("situacao",e.data().situacao().name());
        try { return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(root.toString().getBytes(StandardCharsets.UTF_8))); }
        catch(NoSuchAlgorithmException ex) { throw new IllegalStateException("SHA-256 indisponível."); }
    }
}
