package br.com.portalcolaborador.colaborador.identidade;

import java.util.concurrent.*;
import java.util.function.Function;
import io.github.resilience4j.circuitbreaker.*;
import io.github.resilience4j.bulkhead.*;
import io.github.resilience4j.retry.*;
import io.micrometer.core.instrument.MeterRegistry;
import org.springframework.transaction.annotation.*;

/** Consulta de leitura, ainda não conectada à segurança HTTP geral da M04.03. */
public class ValidadorSessaoInterna implements AutoCloseable {
    private final Function<ValidacaoSessao.Entrada,Boolean> consulta;
    private final CircuitBreaker circuito;
    private final Bulkhead bulkhead;
    private final Retry retry;
    private final ThreadPoolExecutor workers;
    private final java.time.Duration orcamento;
    private final MeterRegistry metrics;
    public ValidadorSessaoInterna(ClienteIdentidade cliente,IdentidadeProperties config,ResilienciaIdentidadeProperties policy,MeterRegistry metrics) {
        this(cliente::validar,config.orcamento(),policy,metrics);
    }
    ValidadorSessaoInterna(Function<ValidacaoSessao.Entrada,Boolean> consulta,java.time.Duration orcamento,ResilienciaIdentidadeProperties policy,MeterRegistry metrics) {
        if(policy.espera().compareTo(orcamento)>0){throw new IllegalArgumentException("ORCAMENTO_IDENTIDADE_INVALIDO");}
        this.consulta=consulta;this.orcamento=orcamento;this.metrics=metrics;
        var cbRegistry=CircuitBreakerRegistry.of(CircuitBreakerConfig.custom().slidingWindowSize(policy.janela()).minimumNumberOfCalls(policy.minimo())
            .failureRateThreshold(policy.percentual()).waitDurationInOpenState(policy.aberto()).permittedNumberOfCallsInHalfOpenState(policy.halfOpen())
            .recordException(failure->failure instanceof IdentidadeIndisponivelException).build());circuito=cbRegistry.circuitBreaker("identidade");
        var bhRegistry=BulkheadRegistry.of(BulkheadConfig.custom().maxConcurrentCalls(policy.concorrentes()).maxWaitDuration(policy.espera()).build());bulkhead=bhRegistry.bulkhead("identidade");
        var retryRegistry=RetryRegistry.of(RetryConfig.custom().maxAttempts(policy.tentativas()).waitDuration(policy.atraso())
            .retryOnException(failure->failure instanceof ClienteIdentidade.FalhaConsulta f && f.transitoria).build());retry=retryRegistry.retry("identidade");
        io.github.resilience4j.micrometer.tagged.TaggedCircuitBreakerMetrics.ofCircuitBreakerRegistry(cbRegistry).bindTo(metrics);
        io.github.resilience4j.micrometer.tagged.TaggedBulkheadMetrics.ofBulkheadRegistry(bhRegistry).bindTo(metrics);
        io.github.resilience4j.micrometer.tagged.TaggedRetryMetrics.ofRetryRegistry(retryRegistry).bindTo(metrics);
        retry.getEventPublisher().onRetry(event->metrics.counter("portal.identidade.retentativas").increment());
        bulkhead.getEventPublisher().onCallRejected(event->metrics.counter("portal.identidade.saturacao").increment());
        workers=new ThreadPoolExecutor(policy.concorrentes(),policy.concorrentes(),30,TimeUnit.SECONDS,new ArrayBlockingQueue<>(policy.concorrentes()),Thread.ofPlatform().daemon(true).name("identidade-http-",0).factory(),new ThreadPoolExecutor.AbortPolicy());
        workers.allowCoreThreadTimeOut(true);
    }
    @Transactional(propagation=Propagation.NEVER)
    public boolean validar(ValidacaoSessao.Entrada entrada) {
        long deadline=System.nanoTime()+orcamento.toNanos();
        try {return bulkhead.executeSupplier(()->executar(entrada,deadline));}
        catch(IdentidadeIndisponivelException failure){throw failure;}
        catch(CallNotPermittedException failure){throw new IdentidadeIndisponivelException(IdentidadeIndisponivelException.Motivo.CIRCUITO_ABERTO);}
        catch(BulkheadFullException | RejectedExecutionException failure){throw new IdentidadeIndisponivelException(IdentidadeIndisponivelException.Motivo.SATURACAO);}
        catch(RuntimeException failure){throw new IdentidadeIndisponivelException();}
    }
    private boolean executar(ValidacaoSessao.Entrada entrada,long deadline) {
        var context=io.micrometer.context.ContextSnapshotFactory.builder().build().captureAll();
        Future<Boolean> future=workers.submit(context.wrap((Callable<Boolean>)()->retry.executeSupplier(()->circuito.executeSupplier(()->consulta.apply(entrada)))));
        try {return future.get(Math.max(1,deadline-System.nanoTime()),TimeUnit.NANOSECONDS);}
        catch(TimeoutException timeout){metrics.counter("portal.identidade.timeouts").increment();future.cancel(true);throw new IdentidadeIndisponivelException(IdentidadeIndisponivelException.Motivo.TIMEOUT);}
        catch(InterruptedException interrupted){future.cancel(true);Thread.currentThread().interrupt();throw new IdentidadeIndisponivelException(IdentidadeIndisponivelException.Motivo.TIMEOUT);}
        catch(ExecutionException failure){
            if(failure.getCause() instanceof IdentidadeIndisponivelException unavailable){throw unavailable;}
            if(failure.getCause() instanceof CallNotPermittedException){throw new IdentidadeIndisponivelException(IdentidadeIndisponivelException.Motivo.CIRCUITO_ABERTO);}
            throw new IdentidadeIndisponivelException();
        }
    }
    CircuitBreaker circuito(){return circuito;}
    @Override public void close(){workers.shutdownNow();try{if(!workers.awaitTermination(3,TimeUnit.SECONDS)){metrics.counter("portal.identidade.encerramento","resultado","incompleto").increment();}}catch(InterruptedException interrupted){Thread.currentThread().interrupt();}}
}
