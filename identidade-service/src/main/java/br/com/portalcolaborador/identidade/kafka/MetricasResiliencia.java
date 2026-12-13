package br.com.portalcolaborador.identidade.kafka;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicLong;
import java.util.concurrent.TimeUnit;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;
import io.micrometer.core.instrument.*;
@Component
public class MetricasResiliencia {
    private static final org.slf4j.Logger LOG=org.slf4j.LoggerFactory.getLogger(MetricasResiliencia.class);
    private final MeterRegistry registry;private final JdbcTemplate jdbc;
    private final ConcurrentHashMap<String,AtomicLong> alerts=new ConcurrentHashMap<>();
    public MetricasResiliencia(MeterRegistry registry,JdbcTemplate jdbc) {
        this.registry=registry;this.jdbc=jdbc;
        Gauge.builder("portal.identidade.quarentenas.abertas",this,m->m.value("SELECT count(*) FROM quarentenas_pessoa WHERE estado<>'RESOLVIDA'" )).register(registry);
        Gauge.builder("portal.identidade.eventos.pendentes",this,m->m.value("SELECT count(*) FROM ocorrencias_kafka WHERE estado='PENDENTE'" )).register(registry);
        Gauge.builder("portal.identidade.particoes.suspensas",this,m->m.value("SELECT count(*) FROM particoes_suspensas WHERE estado='SUSPENSA'" )).register(registry);
        Gauge.builder("portal.identidade.particoes.idade",this,m->m.value("SELECT coalesce(extract(epoch FROM statement_timestamp()-min(i.criada_em)),0) FROM particoes_suspensas p JOIN incidentes_particao i ON i.topico=p.topico AND i.particao=p.particao AND i.offset_origem=p.offset_bloqueado WHERE p.estado='SUSPENSA'" )).baseUnit("seconds").register(registry);
        Gauge.builder("portal.identidade.pendencias.idade",this,m->m.value("SELECT coalesce(extract(epoch FROM statement_timestamp()-min(criada_em)),0) FROM ocorrencias_kafka WHERE estado='PENDENTE'" )).baseUnit("seconds").register(registry);
    }
    private double value(String query) {
        try { var value=jdbc.queryForObject(query,Double.class);return value==null?Double.NaN:value; }
        catch(RuntimeException ex) { alert("METRICAS_INDISPONIVEIS");return Double.NaN; }
    }
    public void falha(FalhaConsumo.Tipo tipo) {
        String name=switch(tipo) {
            case TRANSITORIA -> "transitorias";case PERMANENTE -> "permanentes";case DESCONHECIDA,SUSPENSA -> "isoladas";
        };
        registry.counter("portal.identidade.kafka.falhas."+name).increment();
    }
    public void retryAgendado() { registry.counter("portal.identidade.retry.agendados").increment(); }
    public void quarentena() { alert("NOVA_QUARENTENA"); }
    public void dltConfirmada() { registry.counter("portal.identidade.dlt.confirmadas").increment(); }
    public void dltFalhou() { registry.counter("portal.identidade.dlt.falhas").increment();alert("DLT_FALHOU"); }
    public void isolamentoIndisponivel() { registry.counter("portal.identidade.isolamento.indisponivel").increment();alert("ISOLAMENTO_INDISPONIVEL"); }
    public void suspensao() { alert("PARTICAO_SUSPENSA"); }
    public void recuperacao(String resultado) {
        boolean approved=java.util.Set.of("CONCLUIDA","SEM_PENDENCIAS","PARCIAL").contains(resultado);
        registry.counter("portal.identidade.recuperacoes."+(approved?"aprovadas":"rejeitadas")).increment();
        if(!approved) { alert("RECUPERACAO_REJEITADA"); }
    }
    private void alert(String code) {
        var last=alerts.computeIfAbsent(code,k->new AtomicLong());long now=System.nanoTime(),previous=last.get();
        if((previous==0 || now-previous>=TimeUnit.SECONDS.toNanos(30)) && last.compareAndSet(previous,now)) { LOG.warn("KAFKA_ALERTA codigo={}",code); }
    }
}
