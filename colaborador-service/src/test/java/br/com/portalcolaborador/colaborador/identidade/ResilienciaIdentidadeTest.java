package br.com.portalcolaborador.colaborador.identidade;
import java.time.Duration;
import java.util.*;
import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.Function;
import org.junit.jupiter.api.*;
import io.github.resilience4j.circuitbreaker.CircuitBreaker;
import static org.assertj.core.api.Assertions.*;
import static org.awaitility.Awaitility.await;
class ResilienciaIdentidadeTest {
 private io.micrometer.core.instrument.simple.SimpleMeterRegistry registry;
 private final ValidacaoSessao.Entrada request=new ValidacaoSessao.Entrada(UUID.randomUUID(),UUID.randomUUID(),"COLABORADOR",UUID.randomUUID());
 @BeforeEach void setup(){registry=new io.micrometer.core.instrument.simple.SimpleMeterRegistry();}
 @AfterEach void close(){registry.close();}
 private ResilienciaIdentidadeProperties policy(int capacity){return new ResilienciaIdentidadeProperties(capacity,Duration.ofMillis(10),4,4,50,Duration.ofMillis(100),2,2,Duration.ofMillis(10));}
 private ValidadorSessaoInterna client(Function<ValidacaoSessao.Entrada,Boolean> f){return new ValidadorSessaoInterna(f,Duration.ofSeconds(2),policy(2),registry);}
 @Test void shouldRetryExactlyOnceOnlyForSafeTransientQueryFailures(){var attempts=new AtomicInteger();try(var client=client(r->{if(attempts.incrementAndGet()==1){throw new ClienteIdentidade.FalhaConsulta(true);}return true;})){assertThat(client.validar(request)).isTrue();assertThat(attempts.get()).isEqualTo(2);assertThat(registry.get("portal.identidade.retentativas").counter().count()).isEqualTo(1);}}
 @Test void shouldStopAfterTwoAttemptsAndNeverAuthorizeFallback(){var attempts=new AtomicInteger();try(var client=client(r->{attempts.incrementAndGet();throw new ClienteIdentidade.FalhaConsulta(true);})){assertThatThrownBy(()->client.validar(request)).isInstanceOf(IdentidadeIndisponivelException.class).hasNoCause();assertThat(attempts.get()).isEqualTo(2);}}
 @Test void shouldNotRetryPermanentContractOrApplicationCredentialFailures(){for(boolean auth:List.of(true,false)){var attempts=new AtomicInteger();try(var client=client(r->{attempts.incrementAndGet();if(auth){throw new IdentidadeIndisponivelException();}throw new ClienteIdentidade.FalhaConsulta(false);})){assertThatThrownBy(()->client.validar(request)).isInstanceOf(IdentidadeIndisponivelException.class);assertThat(attempts.get()).isEqualTo(1);}}}
 @Test void shouldNotOpenCircuitForValidNegativeSessionResponses(){try(var client=client(r->false)){for(int i=0;i<8;i++){assertThat(client.validar(request)).isFalse();}assertThat(client.circuito().getState()).isEqualTo(CircuitBreaker.State.CLOSED);}}
 @Test void shouldOpenCircuitRejectCallsAndRecoverThroughHalfOpen(){var attempts=new AtomicInteger();var fail=new java.util.concurrent.atomic.AtomicBoolean(true);try(var client=client(r->{attempts.incrementAndGet();if(fail.get()){throw new IdentidadeIndisponivelException();}return false;})){
 for(int i=0;i<4;i++){assertThatThrownBy(()->client.validar(request)).isInstanceOf(IdentidadeIndisponivelException.class);}assertThat(client.circuito().getState()).isEqualTo(CircuitBreaker.State.OPEN);
 assertThatThrownBy(()->client.validar(request)).isInstanceOf(IdentidadeIndisponivelException.class);assertThat(attempts.get()).isEqualTo(4);
 fail.set(false);await().atMost(Duration.ofSeconds(2)).until(()->{try{client.validar(request);return client.circuito().getState()==CircuitBreaker.State.HALF_OPEN;}catch(IdentidadeIndisponivelException stillOpen){return false;}});
 assertThat(client.validar(request)).isFalse();assertThat(client.circuito().getState()).isEqualTo(CircuitBreaker.State.CLOSED);
 }}
 @Test void shouldBoundTotalBudgetAndCancelInterruptedOperation()throws Exception{var started=new CountDownLatch(1);var interrupted=new CountDownLatch(1);try(var client=new ValidadorSessaoInterna(r->{started.countDown();try{new CountDownLatch(1).await(2,TimeUnit.SECONDS);}catch(InterruptedException e){Thread.currentThread().interrupt();interrupted.countDown();}throw new IdentidadeIndisponivelException();},Duration.ofMillis(80),policy(1),registry)){
 long begin=System.nanoTime();assertThatThrownBy(()->client.validar(request)).isInstanceOf(IdentidadeIndisponivelException.class);assertThat(Duration.ofNanos(System.nanoTime()-begin)).isLessThan(Duration.ofSeconds(1));assertThat(started.getCount()).isZero();assertThat(interrupted.await(1,TimeUnit.SECONDS)).isTrue();assertThat(registry.get("portal.identidade.timeouts").counter().count()).isEqualTo(1);
 }}
 @Test void shouldRejectBulkheadSaturationWithoutRemoteEffectAndReleaseOnCompletion()throws Exception{var started=new CountDownLatch(1);var release=new CountDownLatch(1);var attempts=new AtomicInteger();try(var client=new ValidadorSessaoInterna(r->{attempts.incrementAndGet();started.countDown();try{if(!release.await(1,TimeUnit.SECONDS)){throw new IdentidadeIndisponivelException();}}catch(InterruptedException e){Thread.currentThread().interrupt();throw new IdentidadeIndisponivelException();}return true;},Duration.ofSeconds(2),policy(1),registry);var executor=Executors.newSingleThreadExecutor()){
 var first=executor.submit(()->client.validar(request));try{assertThat(started.await(1,TimeUnit.SECONDS)).isTrue();assertThatThrownBy(()->client.validar(request)).isInstanceOf(IdentidadeIndisponivelException.class);assertThat(attempts.get()).isEqualTo(1);assertThat(registry.get("portal.identidade.saturacao").counter().count()).isEqualTo(1);}finally{release.countDown();}assertThat(first.get(1,TimeUnit.SECONDS)).isTrue();assertThat(client.validar(request)).isTrue();
 }}
}
