package br.com.portalcolaborador.colaborador.outbox;

import java.util.concurrent.atomic.AtomicBoolean;
import jakarta.annotation.PreDestroy;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import br.com.portalcolaborador.colaborador.idempotencia.LimpezaIdempotencia;

@Service
public class PollingOutbox {
    private static final Logger LOG = LoggerFactory.getLogger(PollingOutbox.class);
    private final AquisicoesOutbox claims;
    private final PublicadorOutbox publisher;
    private final OutboxProperties properties;
    private final BackoffOutbox backoff;
    private final MetricasOutbox metrics;
    private final LimpezaIdempotencia idempotencia;
    private final AtomicBoolean executando = new AtomicBoolean(), limpando = new AtomicBoolean();
    private volatile boolean encerrando;
    private long proximoAlerta;
    public PollingOutbox(AquisicoesOutbox claims, PublicadorOutbox publisher, OutboxProperties properties,
            BackoffOutbox backoff, MetricasOutbox metrics, LimpezaIdempotencia idempotencia) {
        this.claims = claims; this.publisher = publisher; this.properties = properties;
        this.backoff = backoff; this.metrics = metrics; this.idempotencia = idempotencia;
    }
    public int processar() {
        if (encerrando || !executando.compareAndSet(false, true)) { return 0; }
        int processados = 0;
        long deadline = System.nanoTime() + properties.getJanela().toNanos();
        try {
            while (!encerrando && !Thread.currentThread().isInterrupted() && processados < properties.getLote() && System.nanoTime() < deadline) {
                var next = claims.adquirir();
                if (next.isEmpty()) { break; }
                var claim = next.orElseThrow(); metrics.adquirida(claim);
                var result = publisher.publicar(claim); processados++; metrics.resultado(result);
                if (result != PublicadorOutbox.Resultado.CONFIRMADO && result != PublicadorOutbox.Resultado.SEM_LEASE) {
                    claims.falhar(claim, result.name(), backoff.atraso(claim.tentativas()));
                    if (result == PublicadorOutbox.Resultado.CONTRATO_INVALIDO) { alertar("OUTBOX_CONTRATO_INVALIDO"); }
                    else { break; } // Sem loop agressivo em broker indisponível/resultado incerto.
                }
            }
            if (metrics.atualizar() >= properties.getAlerta().toSeconds()) { alertar("OUTBOX_PENDENCIA_PROLONGADA"); }
        } catch (RuntimeException ex) {
            // Falha não desfaz ACK; lease recuperável mantém evento durável. Não logar exceção SQL/payload.
            alertar("OUTBOX_PROCESSAMENTO_FALHOU");
        } finally { executando.set(false); }
        return processados;
    }
    public int limpar() {
        if (encerrando || !limpando.compareAndSet(false, true)) { return 0; }
        try { return claims.limparPublicados(properties.getLote()) + idempotencia.limparLote(properties.getLote()); }
        catch (RuntimeException ex) { alertar("OUTBOX_LIMPEZA_FALHOU"); return 0; }
        finally { limpando.set(false); }
    }
    private synchronized void alertar(String codigo) {
        long agora = System.nanoTime();
        if (proximoAlerta == 0 || agora - proximoAlerta >= 0) {
            LOG.warn("{}", codigo); proximoAlerta = agora + properties.getAlerta().toNanos();
        }
    }
    @PreDestroy public void encerrar() { encerrando = true; }
}
