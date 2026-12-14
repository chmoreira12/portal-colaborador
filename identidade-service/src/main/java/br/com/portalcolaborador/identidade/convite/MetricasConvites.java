package br.com.portalcolaborador.identidade.convite;
import io.micrometer.core.instrument.*;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;
import org.springframework.transaction.support.*;
@Component
public class MetricasConvites {
    private final Counter gerados,ativados,rejeitados,enviados,retentativas,falhas;
    private final JdbcTemplate jdbc;
    public MetricasConvites(MeterRegistry registry,JdbcTemplate jdbc) {
        this.jdbc=jdbc;gerados=registry.counter("portal.convites.gerados");ativados=registry.counter("portal.ativacoes.concluidas");
        rejeitados=registry.counter("portal.ativacoes.rejeitadas");enviados=registry.counter("portal.notificacoes.confirmadas");
        retentativas=registry.counter("portal.notificacoes.retentativas");falhas=registry.counter("portal.notificacoes.falhas.definitivas");
        Gauge.builder("portal.notificacoes.pendentes",()->consulta("SELECT count(*)::float8 FROM notificacoes_convite WHERE estado IN ('PENDENTE','ENVIANDO')")).register(registry);
        Gauge.builder("portal.notificacoes.idade.segundos",()->consulta("SELECT COALESCE(EXTRACT(EPOCH FROM statement_timestamp()-min(criada_em)),0)::float8 FROM notificacoes_convite WHERE estado IN ('PENDENTE','ENVIANDO')")).register(registry);
    }
    private double consulta(String sql) {
        try { var value=jdbc.queryForObject(sql,Double.class);return value==null?Double.NaN:Math.max(0,value); }
        catch(RuntimeException ex) { return Double.NaN; }
    }
    private void confirmar(Counter counter) {
        TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() { @Override public void afterCommit() { counter.increment(); } });
    }
    public void auditoria(String operacao) {
        if("EMISSAO".equals(operacao)||"REEMISSAO".equals(operacao)) { confirmar(gerados); }
        else if("ATIVACAO".equals(operacao)) { confirmar(ativados); }
    }
    public void enviado() { confirmar(enviados); }
    public void retentativa() { confirmar(retentativas); }
    public void falhaDefinitiva() { confirmar(falhas); }
    public void falhasDefinitivas(int quantidade) {
        TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() { @Override public void afterCommit() { falhas.increment(quantidade); } });
    }
    public void rejeitado() { rejeitados.increment(); }
}
