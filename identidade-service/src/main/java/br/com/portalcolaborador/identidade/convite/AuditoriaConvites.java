package br.com.portalcolaborador.identidade.convite;
import java.time.*;
import java.util.UUID;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.*;
@Component
public class AuditoriaConvites {
    private final MetricasConvites metrics;
    private final JdbcTemplate jdbc;private final Clock clock;
    public AuditoriaConvites(JdbcTemplate jdbc,Clock clock,MetricasConvites metrics) { this.metrics=metrics;this.jdbc=jdbc;this.clock=clock; }
    @Transactional(propagation=Propagation.MANDATORY)
    public void registrar(UUID conta,String operacao) {
        jdbc.update("INSERT INTO auditoria_ativacao(id,conta_id,operacao,resultado,ocorrido_em) VALUES (?,?,?,'CONCLUIDA',?)",UUID.randomUUID(),conta,operacao,java.sql.Timestamp.from(clock.instant()));
        metrics.auditoria(operacao);
    }
}
