package br.com.portalcolaborador.colaborador.outbox;
import java.util.concurrent.atomic.AtomicLong;
import io.micrometer.core.instrument.*;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;
@Component
public class MetricasOutbox {
    private final JdbcTemplate jdbc;
    private final AtomicLong pendentes = new AtomicLong(), idade = new AtomicLong();
    private final Counter confirmadas, falhas, retentativas, recuperadas;
    public MetricasOutbox(JdbcTemplate jdbc, MeterRegistry registry) {
        this.jdbc = jdbc;
        Gauge.builder("portal.outbox.pendentes", pendentes, AtomicLong::get).register(registry);
        Gauge.builder("portal.outbox.idade.segundos", idade, AtomicLong::get).register(registry);
        confirmadas = registry.counter("portal.outbox.confirmadas"); falhas = registry.counter("portal.outbox.falhas");
        retentativas = registry.counter("portal.outbox.retentativas"); recuperadas = registry.counter("portal.outbox.leases.recuperados");
    }
    public long atualizar() {
        jdbc.query("""
                SELECT count(*) AS quantidade,
                    COALESCE(GREATEST(0, extract(epoch FROM (statement_timestamp() - min(registrado_em)))), 0)::bigint AS idade
                FROM eventos_outbox WHERE estado <> 'PUBLICADO'
                """, rs -> { if (rs.next()) { pendentes.set(rs.getLong("quantidade")); idade.set(rs.getLong("idade")); } return null; });
        return idade.get();
    }
    public void adquirida(AquisicaoOutbox claim) {
        if (claim.tentativas() > 1) { retentativas.increment(); }
        if (claim.recuperada()) { recuperadas.increment(); }
    }
    public void resultado(PublicadorOutbox.Resultado result) {
        if (result == PublicadorOutbox.Resultado.CONFIRMADO) { confirmadas.increment(); }
        else if (result != PublicadorOutbox.Resultado.SEM_LEASE) { falhas.increment(); }
    }
}
