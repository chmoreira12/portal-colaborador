package br.com.portalcolaborador.colaborador.outbox;
import java.time.Instant;
import java.util.UUID;
import jakarta.persistence.*;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

@Entity
@Table(name = "eventos_outbox")
public class EventoOutbox {
    @Id @Column(name = "event_id", nullable = false, updatable = false) private UUID eventId;
    @Column(name = "pessoa_id", nullable = false, updatable = false) private UUID pessoaId;
    @Column(name = "versao_integracao", nullable = false, updatable = false) private Long versaoIntegracao;
    @Column(name = "ocorrido_em", nullable = false, updatable = false) private Instant ocorridoEm;
    @Column(name = "registrado_em", nullable = false, updatable = false) private Instant registradoEm;
    @JdbcTypeCode(SqlTypes.JSON) @Column(nullable = false, updatable = false, columnDefinition = "jsonb") private String payload;
    @Column(nullable = false, length = 12) private String estado = "PENDENTE";
    protected EventoOutbox() { }
    public EventoOutbox(PessoaCadastrada evento, String payload) {
        this.eventId = evento.eventId(); this.pessoaId = evento.pessoaId();
        this.versaoIntegracao = evento.aggregateVersion(); this.ocorridoEm = evento.occurredAt();
        this.registradoEm = Instant.now(); this.payload = payload;
    }
    public UUID getEventId() { return eventId; }
    public UUID getPessoaId() { return pessoaId; }
    public Long getVersaoIntegracao() { return versaoIntegracao; }
    public Instant getOcorridoEm() { return ocorridoEm; }
    public Instant getRegistradoEm() { return registradoEm; }
    public String getPayload() { return payload; }
    public String getEstado() { return estado; }
}
