package br.com.portalcolaborador.identidade.inbox;
import java.time.Instant;
import java.util.UUID;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import br.com.portalcolaborador.identidade.conta.*;
@JsonIgnoreProperties(ignoreUnknown=true)
public record EventoCadastro(UUID eventId,String eventType,int schemaVersion,Instant occurredAt,String producer,
        UUID pessoaId,long aggregateVersion,UUID operationId,Dados data) {
    @JsonIgnoreProperties(ignoreUnknown=true)
    public record Dados(Papel papel,String emailCorporativo,SituacaoCadastral situacao) { }
}
