package br.com.portalcolaborador.identidade.inbox;
import java.util.List;
import java.util.UUID;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;
@Repository
public class InboxRepository {
    public record Processado(UUID eventId,UUID pessoaId,long versao,String tipo,String hash) { }
    private final JdbcTemplate jdbc;
    public InboxRepository(JdbcTemplate jdbc) { this.jdbc=jdbc; }
    public boolean reservar(EventoCadastro e,String hash) {
        return jdbc.update("""
                INSERT INTO eventos_inbox(event_id,pessoa_id,aggregate_version,tipo_evento,hash_conteudo,processado_em)
                VALUES (?,?,?,?,?,statement_timestamp()) ON CONFLICT DO NOTHING
                """,e.eventId(),e.pessoaId(),e.aggregateVersion(),e.eventType(),hash)==1;
    }
    public List<Processado> existentes(EventoCadastro e) {
        return jdbc.query("""
                SELECT event_id,pessoa_id,aggregate_version,tipo_evento,hash_conteudo FROM eventos_inbox
                WHERE event_id=? OR (pessoa_id=? AND aggregate_version=?) ORDER BY event_id FOR UPDATE
                """,(rs,row)->new Processado(rs.getObject(1,UUID.class),rs.getObject(2,UUID.class),rs.getLong(3),rs.getString(4),rs.getString(5)),
                e.eventId(),e.pessoaId(),e.aggregateVersion());
    }
}
