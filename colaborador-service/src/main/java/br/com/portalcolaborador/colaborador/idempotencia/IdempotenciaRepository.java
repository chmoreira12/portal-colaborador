package br.com.portalcolaborador.colaborador.idempotencia;
import java.sql.Timestamp;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

@Repository
public class IdempotenciaRepository {
    private final JdbcTemplate jdbc;
    public IdempotenciaRepository(JdbcTemplate jdbc) { this.jdbc = jdbc; }
    public void validarIsolamento() {
        Integer isolation = jdbc.execute((org.springframework.jdbc.core.ConnectionCallback<Integer>) java.sql.Connection::getTransactionIsolation);
        if (!Integer.valueOf(java.sql.Connection.TRANSACTION_READ_COMMITTED).equals(isolation)) {
            throw new org.springframework.transaction.IllegalTransactionStateException("Idempotência exige READ_COMMITTED.");
        }
    }
    public boolean reservar(UUID id, IdentidadeComando comando, String hash, String tipo) {
        return jdbc.update("""
                INSERT INTO comandos_idempotentes (id, ator_id, metodo, recurso, chave, hash_entrada, tipo_resultado, estado, criado_em)
                VALUES (?, ?, ?, ?, ?, ?, ?, 'PENDENTE', CURRENT_TIMESTAMP)
                ON CONFLICT (ator_id, metodo, recurso, chave) DO NOTHING
                """, id, comando.contexto().ator(), comando.metodo(), comando.recurso(), comando.contexto().chave(), hash, tipo) == 1;
    }
    List<ResultadoIdempotente> bloquear(IdentidadeComando comando) {
        return jdbc.query("""
                SELECT id, hash_entrada, tipo_resultado, resposta::text, estado FROM comandos_idempotentes
                WHERE ator_id = ? AND metodo = ? AND recurso = ? AND chave = ? FOR UPDATE
                """, (rs, row) -> new ResultadoIdempotente(rs.getObject("id", UUID.class), rs.getString("hash_entrada"),
                        rs.getString("tipo_resultado"), rs.getString("resposta"), rs.getString("estado")),
                comando.contexto().ator(), comando.metodo(), comando.recurso(), comando.contexto().chave());
    }
    public void concluir(UUID id, String resposta, UUID pessoaId, Instant concluido, Instant expira) {
        int changed = jdbc.update("""
                UPDATE comandos_idempotentes SET resposta = CAST(? AS jsonb), pessoa_id = ?, estado = 'CONCLUIDA',
                    concluido_em = ?, expira_em = ? WHERE id = ? AND estado = 'PENDENTE'
                """, resposta, pessoaId, Timestamp.from(concluido), Timestamp.from(expira), id);
        if (changed != 1) { throw new IllegalStateException("Reserva idempotente indisponível."); }
    }
    public int limparLote(Instant agora, int limite) {
        return jdbc.update("""
                DELETE FROM comandos_idempotentes WHERE id IN (
                    SELECT c.id FROM comandos_idempotentes c
                    WHERE c.estado = 'CONCLUIDA' AND c.expira_em <= ?
                    AND NOT EXISTS (SELECT 1 FROM eventos_outbox o WHERE o.pessoa_id = c.pessoa_id AND o.estado <> 'PUBLICADO')
                    ORDER BY c.expira_em, c.id LIMIT ? FOR UPDATE OF c SKIP LOCKED)
                """, Timestamp.from(agora), limite);
    }
}
