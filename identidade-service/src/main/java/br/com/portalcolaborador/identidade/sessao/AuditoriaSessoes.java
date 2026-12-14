package br.com.portalcolaborador.identidade.sessao;
import java.time.Clock;
import java.sql.Timestamp;
import java.util.UUID;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.*;
@Service
public class AuditoriaSessoes {
    private final MetricasSessoes metricas;
    private final JdbcTemplate jdbc;private final Clock clock;
    public AuditoriaSessoes(JdbcTemplate jdbc,Clock clock,MetricasSessoes metricas) {this.jdbc=jdbc;this.clock=clock;this.metricas=metricas;}
    @Transactional(propagation=Propagation.MANDATORY)
    public void registrar(UUID conta,UUID pessoa,UUID sessao,EventoSessao evento,String resultado,String codigo) {
        jdbc.update("INSERT INTO auditoria_sessoes(id,conta_id,pessoa_id,sessao_id,operacao,resultado,codigo,ocorrido_em) VALUES (?,?,?,?,?,?,?,?)",
            UUID.randomUUID(),conta,pessoa,sessao,evento.name(),resultado,codigo,Timestamp.from(clock.instant()));
        org.springframework.transaction.support.TransactionSynchronizationManager.registerSynchronization(new org.springframework.transaction.support.TransactionSynchronization() {
            @Override public void afterCommit() {
                try {metricas.registrar(evento,resultado);}
                catch(RuntimeException unavailable) {org.slf4j.LoggerFactory.getLogger(AuditoriaSessoes.class).warn("METRICA_SESSAO_INDISPONIVEL");}
            }
        });
    }
    @Transactional(timeout=5)
    public void rejeitada(EventoSessao evento,String codigo) { registrar(null,null,null,evento,"REJEITADA",codigo); }
}
