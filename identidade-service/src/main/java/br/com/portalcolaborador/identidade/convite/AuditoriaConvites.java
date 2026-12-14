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
    public enum Falha { TOKEN_INVALIDO, SENHA_INVALIDA, FALHA_INTERNA }
    /** Nova transação ordinária após a operação rejeitada ter terminado; nenhum token/identificador declarado. */
    @Transactional(timeout=10)
    public void rejeitar(Falha motivo) {
        jdbc.update("INSERT INTO auditoria_ativacao(id,conta_id,operacao,resultado,codigo,ocorrido_em) VALUES (?,NULL,'ATIVACAO','REJEITADA',?,?)",UUID.randomUUID(),motivo.name(),java.sql.Timestamp.from(clock.instant()));
    }

}
