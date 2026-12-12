package br.com.portalcolaborador.colaborador.outbox;

import java.time.Duration;
import java.util.Optional;
import java.util.UUID;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

/** Somente transações curtas; relógio do PostgreSQL governa elegibilidade/lease/retencão. */
@Service
@Transactional(propagation = Propagation.REQUIRES_NEW, timeout = 5)
public class AquisicoesOutbox {
    private final JdbcTemplate jdbc;
    private final OutboxProperties properties;
    public AquisicoesOutbox(JdbcTemplate jdbc, OutboxProperties properties) { this.jdbc = jdbc; this.properties = properties; }
    public Optional<AquisicaoOutbox> adquirir() {
        var token = UUID.randomUUID();
        return jdbc.query("""
                WITH candidato AS (
                    SELECT o.event_id, (o.estado = 'EM_ENVIO') AS recuperada FROM eventos_outbox o
                    WHERE o.estado <> 'PUBLICADO' AND o.proxima_tentativa <= statement_timestamp()
                    AND (o.estado = 'PENDENTE' OR o.lease_expira_em <= statement_timestamp())
                    AND NOT EXISTS (SELECT 1 FROM eventos_outbox anterior
                        WHERE anterior.pessoa_id = o.pessoa_id AND anterior.versao_integracao < o.versao_integracao
                        AND anterior.estado <> 'PUBLICADO')
                    ORDER BY o.proxima_tentativa, o.registrado_em, o.event_id
                    LIMIT 1 FOR UPDATE OF o SKIP LOCKED
                )
                UPDATE eventos_outbox o SET estado = 'EM_ENVIO', aquisicao_token = ?,
                    lease_expira_em = statement_timestamp() + (? * interval '1 millisecond'), tentativas = o.tentativas + 1
                FROM candidato c WHERE o.event_id = c.event_id
                RETURNING o.event_id, o.pessoa_id, o.versao_integracao, o.payload::text, o.tentativas, c.recuperada
                """, (rs, row) -> new AquisicaoOutbox(rs.getObject("event_id", UUID.class), rs.getObject("pessoa_id", UUID.class),
                    rs.getLong("versao_integracao"), rs.getString("payload"), token, rs.getLong("tentativas"), rs.getBoolean("recuperada")),
                token, properties.getLease().toMillis()).stream().findFirst();
    }
    public boolean vigente(AquisicaoOutbox claim) {
        return Boolean.TRUE.equals(jdbc.queryForObject("""
                SELECT EXISTS(SELECT 1 FROM eventos_outbox WHERE event_id = ? AND aquisicao_token = ?
                    AND estado = 'EM_ENVIO' AND lease_expira_em > statement_timestamp())
                """, Boolean.class, claim.eventId(), claim.token()));
    }
    public boolean confirmar(AquisicaoOutbox claim) {
        return jdbc.update("""
                UPDATE eventos_outbox SET estado = 'PUBLICADO', publicado_em = statement_timestamp(),
                    aquisicao_token = NULL, lease_expira_em = NULL, ultima_falha = NULL
                WHERE event_id = ? AND aquisicao_token = ? AND estado = 'EM_ENVIO' AND lease_expira_em > statement_timestamp()
                """, claim.eventId(), claim.token()) == 1;
    }
    public boolean falhar(AquisicaoOutbox claim, String codigo, Duration atraso) {
        if (!java.util.Set.of("KAFKA_INDISPONIVEL","ACK_INCERTO","CONTRATO_INVALIDO","CONFIRMACAO_FALHOU","ENVIO_INTERROMPIDO").contains(codigo)
                || atraso.isNegative() || atraso.isZero()) { throw new IllegalArgumentException("Falha Outbox inválida."); }
        return jdbc.update("""
                UPDATE eventos_outbox SET estado = 'PENDENTE', aquisicao_token = NULL, lease_expira_em = NULL,
                    ultima_falha = ?, proxima_tentativa = statement_timestamp() + (? * interval '1 millisecond')
                WHERE event_id = ? AND aquisicao_token = ? AND estado = 'EM_ENVIO' AND lease_expira_em > statement_timestamp()
                """, codigo, atraso.toMillis(), claim.eventId(), claim.token()) == 1;
    }
    public int limparPublicados(int limite) {
        return jdbc.update("""
                DELETE FROM eventos_outbox WHERE event_id IN (SELECT event_id FROM eventos_outbox
                    WHERE estado = 'PUBLICADO' AND publicado_em <= statement_timestamp() - (? * interval '1 millisecond')
                    ORDER BY publicado_em, event_id LIMIT ? FOR UPDATE SKIP LOCKED)
                """, properties.getRetencao().toMillis(), limite);
    }
}
