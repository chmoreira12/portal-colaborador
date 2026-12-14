package br.com.portalcolaborador.identidade;

import java.time.Duration;
import java.util.*;
import java.util.concurrent.*;
import org.apache.kafka.clients.admin.*;
import org.apache.kafka.clients.consumer.*;
import org.apache.kafka.clients.producer.ProducerRecord;
import org.apache.kafka.common.TopicPartition;
import org.apache.kafka.common.serialization.StringDeserializer;
import org.junit.jupiter.api.*;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.system.*;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.kafka.config.*;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.listener.*;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoSpyBean;
import org.testcontainers.containers.Network;
import org.testcontainers.junit.jupiter.*;
import org.testcontainers.kafka.KafkaContainer;
import org.testcontainers.postgresql.PostgreSQLContainer;
import org.testcontainers.utility.MountableFile;
import br.com.portalcolaborador.identidade.kafka.*;
import br.com.portalcolaborador.identidade.quarentena.*;
import br.com.portalcolaborador.identidade.recuperacao.*;
import static org.assertj.core.api.Assertions.*;
import static org.awaitility.Awaitility.await;
import static org.mockito.Mockito.*;

@SpringBootTest @ActiveProfiles("test") @Testcontainers
@ExtendWith(OutputCaptureExtension.class)
class KafkaResilienciaIT {
    static final String TOPIC=QuarentenaStore.TOPIC;
    String group;double retriesBefore;
    static final Network network=Network.newNetwork();
    @Container @ServiceConnection static final PostgreSQLContainer postgres=new PostgreSQLContainer("postgres:18.7")
        .withDatabaseName("identidade_db").withUsername("identidade_user").withPassword(UUID.randomUUID().toString());
    @Container @ServiceConnection static final KafkaContainer kafka=new KafkaContainer("apache/kafka:4.2.2")
        .withNetwork(network).withNetworkAliases("kafka").withListener("kafka:29092").withEnv("KAFKA_HEAP_OPTS","-Xms256m -Xmx512m")
        .withCopyFileToContainer(MountableFile.forHostPath(java.nio.file.Path.of("../infrastructure/docker/kafka/init/01-create-topics.sh").toAbsolutePath().normalize()),"/tmp/topics.sh");
    @BeforeAll static void topics() throws Exception { assertThat(kafka.execInContainer("/bin/bash","/tmp/topics.sh").getExitCode()).isZero(); }
    @AfterAll static void network() { kafka.stop();network.close(); }
    @Autowired KafkaListenerEndpointRegistry registry;@Autowired KafkaTemplate<String,String> producer;
    @Autowired io.micrometer.core.instrument.MeterRegistry metrics;
    @Autowired JdbcTemplate jdbc;@Autowired CadastroListener listener;@Autowired RecuperacaoOperacional recovery;
    @Autowired ConcurrentKafkaListenerContainerFactory<String,String> factory;
    @MockitoSpyBean QuarentenaStore store;@MockitoSpyBean FluxoCadastroKafka flow;
    QuarentenaStore storeTarget;FluxoCadastroKafka flowTarget;
    MessageListenerContainer container() { return registry.getListenerContainer("pessoas-cadastro"); }
    @BeforeEach void start() throws Exception {
        storeTarget=org.springframework.test.util.AopTestUtils.getUltimateTargetObject(store);flowTarget=org.springframework.test.util.AopTestUtils.getUltimateTargetObject(flow);
        retriesBefore=metrics.counter("portal.identidade.retry.agendados").count();
        group="resiliencia-"+UUID.randomUUID();container().getContainerProperties().setGroupId(group);
        // Grupo efêmero por cenário: posição inicial definida ANTES de produzir seus dados.
        // Reinícios/rebalances dentro do cenário reutilizam o grupo sem reset de offsets.
        var setup=new KafkaConsumer<String,String>(Map.of(ConsumerConfig.BOOTSTRAP_SERVERS_CONFIG,kafka.getBootstrapServers(),ConsumerConfig.GROUP_ID_CONFIG,group,
            ConsumerConfig.ENABLE_AUTO_COMMIT_CONFIG,false,ConsumerConfig.KEY_DESERIALIZER_CLASS_CONFIG,StringDeserializer.class,
            ConsumerConfig.VALUE_DESERIALIZER_CLASS_CONFIG,StringDeserializer.class,ConsumerConfig.REQUEST_TIMEOUT_MS_CONFIG,5000,ConsumerConfig.DEFAULT_API_TIMEOUT_MS_CONFIG,10000));
        try {
            var partitions=List.of(new TopicPartition(TOPIC,0),new TopicPartition(TOPIC,1),new TopicPartition(TOPIC,2));setup.assign(partitions);
            var initial=new HashMap<TopicPartition,OffsetAndMetadata>();setup.endOffsets(partitions,Duration.ofSeconds(10)).forEach((tp,offset)->initial.put(tp,new OffsetAndMetadata(offset)));
            setup.commitSync(initial,Duration.ofSeconds(10));
        } finally { setup.close(org.apache.kafka.clients.consumer.CloseOptions.timeout(Duration.ofSeconds(5))); }
        container().start();await().atMost(Duration.ofSeconds(30)).until(()->container().getAssignedPartitions()!=null && container().getAssignedPartitions().size()==3);
    }
    @AfterEach void cleanup(CapturedOutput logs) {
        container().stop();container().resume();
        for(int partition=0;partition<3;partition++) { container().resumePartition(new TopicPartition(TOPIC,partition)); }
        jdbc.execute("DROP TRIGGER IF EXISTS trg_it_fault ON contas");jdbc.execute("DROP FUNCTION IF EXISTS it_fault()");
        jdbc.execute("ALTER TABLE ocorrencias_kafka DROP CONSTRAINT IF EXISTS ck_it_confirm");
        jdbc.execute("ALTER TABLE quarentenas_pessoa DROP CONSTRAINT IF EXISTS ck_it_quarantine");
        for(int i=0;i<=4;i++) { jdbc.execute("DROP SEQUENCE IF EXISTS it_attempt_"+i); }
        jdbc.update("DELETE FROM auditoria_recuperacao");jdbc.update("DELETE FROM recuperacoes_kafka");
        jdbc.update("DELETE FROM incidentes_particao");jdbc.update("DELETE FROM particoes_suspensas");
        jdbc.update("DELETE FROM ocorrencias_kafka");jdbc.update("DELETE FROM quarentenas_pessoa");jdbc.update("DELETE FROM eventos_inbox");
        jdbc.update("DELETE FROM contas");jdbc.update("DELETE FROM restricoes_pessoa");jdbc.update("DELETE FROM protecoes_pessoa");
        assertThat(logs.getAll()).doesNotContain("fixture.","private-token","private SQL fixture@");
    }
    String payload(UUID person) { return EventosTeste.evento(UUID.randomUUID(),person,"GERENTE","fixture."+person+"@empresa.example.com","ATIVO"); }
    long send(UUID person,String raw,int partition) throws Exception {
        var record=new ProducerRecord<String,String>(TOPIC,partition,person==null?null:person.toString(),raw);
        record.headers().add("Authorization","private-token".getBytes(java.nio.charset.StandardCharsets.UTF_8));
        return producer.send(record).get(20,TimeUnit.SECONDS).getRecordMetadata().offset();
    }
    long offset(int partition) throws Exception {
        var admin=AdminClient.create(Map.of(AdminClientConfig.BOOTSTRAP_SERVERS_CONFIG,kafka.getBootstrapServers(),
            AdminClientConfig.REQUEST_TIMEOUT_MS_CONFIG,5000,AdminClientConfig.DEFAULT_API_TIMEOUT_MS_CONFIG,10000));
        try { var o=admin.listConsumerGroupOffsets(group).partitionsToOffsetAndMetadata().get(10,TimeUnit.SECONDS).get(new TopicPartition(TOPIC,partition));return o==null?-1:o.offset(); }
        catch(ExecutionException ex) { if(ex.getCause() instanceof org.apache.kafka.common.errors.GroupIdNotFoundException) { return -1; }throw ex; }
        finally { admin.close(Duration.ofSeconds(5)); }
    }
    void committed(long offset,int partition) { await().atMost(Duration.ofSeconds(45)).untilAsserted(()->assertThat(offset(partition)).isGreaterThan(offset)); }
    long accounts(UUID person) { return jdbc.queryForObject("SELECT count(*) FROM contas WHERE pessoa_id=?",Long.class,person); }
    PedidoRecuperacao pedido() { return new PedidoRecuperacao(UUID.randomUUID(),"iam:operador",PedidoRecuperacao.Motivo.INFRAESTRUTURA_RESTAURADA); }
    void fault(int failures,String state) {
        for(int i=0;i<=4;i++) { jdbc.execute("CREATE SEQUENCE it_attempt_"+i); }
        jdbc.execute("""
            CREATE FUNCTION it_fault() RETURNS trigger LANGUAGE plpgsql AS $$
            DECLARE attempt BIGINT;
            BEGIN
                attempt := nextval('it_attempt_0');
                IF attempt <= 4 THEN PERFORM setval('it_attempt_' || attempt,txid_current()); END IF;
                IF attempt <= %d THEN RAISE EXCEPTION USING ERRCODE='%s', MESSAGE='IT_FAILURE'; END IF;
                RETURN NEW;
            END $$
            """.formatted(failures,state));
        jdbc.execute("CREATE TRIGGER trg_it_fault BEFORE INSERT ON contas FOR EACH ROW EXECUTE FUNCTION it_fault()");
    }
    @Test void shouldRetryTransientFailureInNewTransactionsThenCommitOffset(CapturedOutput logs) throws Exception {
        fault(2,"40001");var person=UUID.randomUUID();long source=send(person,payload(person),0);committed(source,0);
        assertThat(accounts(person)).isEqualTo(1);assertThat(jdbc.queryForObject("SELECT last_value FROM it_attempt_0",Long.class)).isEqualTo(3);
        var txids=new HashSet<Long>();for(int i=1;i<=3;i++) { txids.add(jdbc.queryForObject("SELECT last_value FROM it_attempt_"+i,Long.class)); }
        assertThat(txids).hasSize(3);assertThat(metrics.counter("portal.identidade.retry.agendados").count()-retriesBefore).isEqualTo(2);assertThat(store.aberta(person)).isFalse();
        assertThat(logs.getAll()).doesNotContain("fixture.","private-token");
    }
    @Test void shouldStopRetryingAsSoonAsFailureBecomesPermanent() throws Exception {
        fault(4,"40001");
        jdbc.execute("""
            CREATE OR REPLACE FUNCTION it_fault() RETURNS trigger LANGUAGE plpgsql AS $$
            DECLARE attempt BIGINT;
            BEGIN
                attempt := nextval('it_attempt_0');
                IF attempt=1 THEN RAISE EXCEPTION USING ERRCODE='40001',MESSAGE='IT_TRANSIENT'; END IF;
                RAISE EXCEPTION USING ERRCODE='23514',MESSAGE='IT_PERMANENT';
            END $$
            """);
        var person=UUID.randomUUID();long source=send(person,payload(person),0);committed(source,0);
        assertThat(jdbc.queryForObject("SELECT last_value FROM it_attempt_0",Long.class)).isEqualTo(2);
        assertThat(store.buscar(TOPIC,0,source).orElseThrow().codigo()).isEqualTo("PERSISTENCIA_FALHOU");
    }
    @Test void shouldExhaustExactlyThreeRetriesThenQuarantineAndConfirmDlt() throws Exception {
        fault(4,"40001");var person=UUID.randomUUID();long source=send(person,payload(person),0);committed(source,0);
        assertThat(jdbc.queryForObject("SELECT last_value FROM it_attempt_0",Long.class)).isEqualTo(4);
        assertThat(accounts(person)).isZero();assertThat(store.aberta(person)).isTrue();
        assertThat(metrics.counter("portal.identidade.retry.agendados").count()-retriesBefore).isEqualTo(3);
        assertThat(metrics.get("portal.identidade.quarentenas.abertas").gauge().value()).isEqualTo(1);
        assertThat(metrics.get("portal.identidade.eventos.pendentes").gauge().value()).isEqualTo(1);
        var e=store.buscar(TOPIC,0,source).orElseThrow();assertThat(e.dlt()).isEqualTo("CONFIRMADA");
        assertThat(e.codigo()).isEqualTo("PERSISTENCIA_TEMPORARIA");
    }
    @Test void shouldNotRetryPermanentFailure() throws Exception {
        fault(10,"23514");var person=UUID.randomUUID();long source=send(person,payload(person),0);committed(source,0);
        assertThat(jdbc.queryForObject("SELECT last_value FROM it_attempt_0",Long.class)).isEqualTo(1);
        assertThat(store.buscar(TOPIC,0,source).orElseThrow().dlt()).isEqualTo("CONFIRMADA");assertThat(accounts(person)).isZero();
    }
    @Test void shouldRetainLaterEventsButContinueHealthyAggregateInSamePartition() throws Exception {
        var person=UUID.randomUUID();var original=payload(person);long first=send(person,original.replace("\"schemaVersion\":1","\"schemaVersion\":2"),0);committed(first,0);
        long later=send(person,original,0);committed(later,0);long duplicate=send(person,original,0);committed(duplicate,0);
        assertThat(accounts(person)).isZero();assertThat(store.buscar(TOPIC,0,later).orElseThrow().origem()).isEqualTo("POSTERIOR");
        assertThat(store.buscar(TOPIC,0,duplicate).orElseThrow().estado()).isEqualTo("PENDENTE");
        var healthy=UUID.randomUUID();long next=send(healthy,payload(healthy),0);committed(next,0);assertThat(accounts(healthy)).isEqualTo(1);
        assertThat(recovery.pessoa(person,pedido())).isEqualTo("REJEITADA");assertThat(store.aberta(person)).isTrue();
    }
    @Test void shouldKeepOriginalOffsetAfterDltAckUntilDatabaseConfirmationAndReplaySameIdentity(CapturedOutput logs) throws Exception {
        jdbc.execute("ALTER TABLE ocorrencias_kafka ADD CONSTRAINT ck_it_confirm CHECK(estado_dlt <> 'CONFIRMADA')");
        var person=UUID.randomUUID();long source=send(person,payload(person).replace("\"aggregateVersion\":1","\"aggregateVersion\":2"),0);
        UUID occurrence;
        try {
            await().atMost(Duration.ofSeconds(25)).until(()->store.buscar(TOPIC,0,source).isPresent());occurrence=store.buscar(TOPIC,0,source).orElseThrow().id();
            try(var consumer=inspector()) {
                var tp=new TopicPartition(PublicadorDlt.TOPIC,0);consumer.assign(List.of(tp));consumer.seekToBeginning(List.of(tp));
                var messages=new ArrayList<String>();
                await().atMost(Duration.ofSeconds(30)).untilAsserted(()->{
                    for(var r:consumer.poll(Duration.ofMillis(500))) { if(r.value().contains(occurrence.toString())) {
                        messages.add(r.value());assertThat(r.value()).doesNotContain("fixture.","private-token","payload","SQL","stack");
                        for(var h:r.headers()) { assertThat(h.key()).isIn("traceparent","tracestate"); }
                    } }
                    assertThat(messages).hasSizeGreaterThanOrEqualTo(2);
                });
                assertThat(new HashSet<>(messages)).hasSize(1);
            }
            assertThat(offset(0)).isLessThanOrEqualTo(source);assertThat(store.buscar(occurrence).dlt()).isEqualTo("PENDENTE");
        } finally { jdbc.execute("ALTER TABLE ocorrencias_kafka DROP CONSTRAINT ck_it_confirm"); }
        committed(source,0);assertThat(store.buscar(TOPIC,0,source).orElseThrow().id()).isEqualTo(occurrence);
        assertThat(logs.getAll()).doesNotContain("fixture.","private-token");
    }
    KafkaConsumer<String,String> inspector() {
        return new KafkaConsumer<>(Map.of(ConsumerConfig.BOOTSTRAP_SERVERS_CONFIG,kafka.getBootstrapServers(),ConsumerConfig.ENABLE_AUTO_COMMIT_CONFIG,false,
            ConsumerConfig.KEY_DESERIALIZER_CLASS_CONFIG,StringDeserializer.class,ConsumerConfig.VALUE_DESERIALIZER_CLASS_CONFIG,StringDeserializer.class,
            ConsumerConfig.REQUEST_TIMEOUT_MS_CONFIG,5000,ConsumerConfig.DEFAULT_API_TIMEOUT_MS_CONFIG,10000));
    }
    @Test void shouldNotReleaseOffsetWhenQuarantinePersistenceFails() throws Exception {
        jdbc.execute("ALTER TABLE quarentenas_pessoa ADD CONSTRAINT ck_it_quarantine CHECK(false)");
        var attempted=new CountDownLatch(1);doAnswer(invocation->{attempted.countDown();return invocation.callRealMethod();}).when(storeTarget).registrar(any(),anyString());
        var person=UUID.randomUUID();long source=send(person,payload(person).replace("\"schemaVersion\":1","\"schemaVersion\":2"),0);
        try {
            assertThat(attempted.await(20,TimeUnit.SECONDS)).isTrue();container().stop();assertThat(offset(0)).isLessThanOrEqualTo(source);
            assertThat(store.buscar(TOPIC,0,source)).isEmpty();assertThat(store.aberta(person)).isFalse();
        } finally { jdbc.execute("ALTER TABLE quarentenas_pessoa DROP CONSTRAINT ck_it_quarantine");doCallRealMethod().when(storeTarget).registrar(any(),anyString()); }
        container().start();committed(source,0);assertThat(store.aberta(person)).isTrue();
    }
    @Test void shouldRecoverFromRealPostgresConnectionOutageWithoutPartialEffects() throws Exception {
        var paused=new java.util.concurrent.atomic.AtomicBoolean();
        doAnswer(invocation->{if(org.springframework.transaction.support.TransactionSynchronizationManager.isActualTransactionActive() && paused.compareAndSet(false,true)) { postgres.getDockerClient().pauseContainerCmd(postgres.getContainerId()).exec(); }return invocation.callRealMethod();})
            .when(storeTarget).suspensao(anyString(),anyInt());
        var person=UUID.randomUUID();double failures=metrics.counter("portal.identidade.eventos.falhas").count();
        try {
            long source=send(person,payload(person),0);
            // A falha sanitizada, após timeout real de socket, confirma o fim da tentativa.
            await().atMost(Duration.ofSeconds(30)).until(()->metrics.counter("portal.identidade.eventos.falhas").count()>failures);
            doCallRealMethod().when(storeTarget).suspensao(anyString(),anyInt());
            postgres.getDockerClient().unpauseContainerCmd(postgres.getContainerId()).exec();paused.set(false);committed(source,0);assertThat(accounts(person)).isEqualTo(1);
        } finally {
            if(paused.get()) { postgres.getDockerClient().unpauseContainerCmd(postgres.getContainerId()).exec(); }
            doCallRealMethod().when(storeTarget).suspensao(anyString(),anyInt());
        }
    }
    @Test void shouldResumeDltAfterRealBrokerOutageAndRestartWithoutLosingOccurrence() throws Exception {
        double failedBefore=metrics.counter("portal.identidade.dlt.falhas").count();
        var paused=new java.util.concurrent.atomic.AtomicBoolean();var acknowledged=new CountDownLatch(1);
        doAnswer(invocation->{var e=invocation.callRealMethod();if(!acknowledged.await(10,TimeUnit.SECONDS)) { throw new IllegalStateException("TESTE_TIMEOUT"); }
            if(paused.compareAndSet(false,true)) { kafka.getDockerClient().pauseContainerCmd(kafka.getContainerId()).exec(); }return e;}).when(storeTarget).registrar(any(),anyString());
        var person=UUID.randomUUID();long source=send(person,payload(person).replace("\"schemaVersion\":1","\"schemaVersion\":2"),0);
        acknowledged.countDown();
        try {
            await().atMost(Duration.ofSeconds(20)).until(paused::get);
            await().atMost(Duration.ofSeconds(20)).until(()->store.buscar(TOPIC,0,source).isPresent());
            container().stop();
            // stop pode retornar pelo shutdown timeout antes de send/get terminar; observar a falha real antes de restaurar o broker.
            await().atMost(Duration.ofSeconds(25)).until(()->metrics.counter("portal.identidade.dlt.falhas").count()>failedBefore);
            assertThat(store.buscar(TOPIC,0,source).orElseThrow().dlt()).isEqualTo("PENDENTE");
        } finally {
            if(paused.get()) { kafka.getDockerClient().unpauseContainerCmd(kafka.getContainerId()).exec(); }
            doCallRealMethod().when(storeTarget).registrar(any(),anyString());
        }
        await().atMost(Duration.ofSeconds(25)).until(()->!container().isRunning() && (container().getAssignedPartitions()==null || container().getAssignedPartitions().isEmpty()));
        assertThat(offset(0)).isLessThanOrEqualTo(source);container().start();committed(source,0);
        assertThat(store.buscar(TOPIC,0,source).orElseThrow().dlt()).isEqualTo("CONFIRMADA");assertThat(accounts(person)).isZero();
    }
    @Test void shouldSuspendUnknownFailureAndRecoverOriginalOffsetWithoutReset() throws Exception {
        doThrow(new IllegalStateException("private SQL fixture@empresa.example.com")).when(flowTarget).processar(any());
        var person=UUID.randomUUID();long source=send(person,payload(person),0);
        await().atMost(Duration.ofSeconds(20)).until(()->store.suspensao(TOPIC,0).isPresent());
        assertThat(offset(0)).isLessThanOrEqualTo(source);assertThat(accounts(person)).isZero();
        container().stop();doCallRealMethod().when(flowTarget).processar(any());var operation=pedido();
        assertThat(recovery.particao(0,operation)).isEqualTo("CONCLUIDA");assertThat(recovery.particao(0,operation)).isEqualTo("CONCLUIDA");
        container().resumePartition(new TopicPartition(TOPIC,0));container().start();committed(source,0);assertThat(accounts(person)).isEqualTo(1);
    }
    @Test void shouldIsolateBadKeysAcrossRestartAndRedistributionWhileHealthyPartitionsContinue() throws Exception {
        var absent=UUID.randomUUID();long invalid=send(null,payload(absent),2);
        await().atMost(Duration.ofSeconds(20)).until(()->store.suspensao(TOPIC,2).isPresent());
        var behind=UUID.randomUUID();send(behind,payload(behind),2);var healthy=UUID.randomUUID();long healthyOffset=send(healthy,payload(healthy),1);committed(healthyOffset,1);
        assertThat(accounts(healthy)).isEqualTo(1);assertThat(accounts(behind)).isZero();assertThat(offset(2)).isLessThanOrEqualTo(invalid);
        container().stop();container().start();
        await().atMost(Duration.ofSeconds(25)).until(()->container().getAssignedPartitions()!=null && container().getAssignedPartitions().size()==3);
        var second=factory.createContainer(TOPIC);second.getContainerProperties().setGroupId(group);
        second.setupMessageListener((org.springframework.kafka.listener.MessageListener<String,String>)listener::receber);
        try {
            second.start();await().atMost(Duration.ofSeconds(30)).until(()->second.getAssignedPartitions()!=null && !second.getAssignedPartitions().isEmpty()
                && container().getAssignedPartitions()!=null && !container().getAssignedPartitions().isEmpty());
            var other=UUID.randomUUID();long otherOffset=send(other,payload(other),0);committed(otherOffset,0);
            assertThat(accounts(other)).isEqualTo(1);assertThat(accounts(behind)).isZero();assertThat(offset(2)).isLessThanOrEqualTo(invalid);
            long badString=producer.send(new ProducerRecord<>(TOPIC,0,"invalid-key",payload(UUID.randomUUID()))).get(20,TimeUnit.SECONDS).getRecordMetadata().offset();
            await().atMost(Duration.ofSeconds(20)).until(()->store.suspensao(TOPIC,0).isPresent());assertThat(offset(0)).isLessThanOrEqualTo(badString);
            long ambiguous=send(UUID.randomUUID(),payload(UUID.randomUUID()),1);
            await().atMost(Duration.ofSeconds(20)).until(()->store.suspensao(TOPIC,1).isPresent());assertThat(offset(1)).isLessThanOrEqualTo(ambiguous);
            assertThat(recovery.particao(2,pedido())).isEqualTo("REJEITADA");assertThat(store.suspensao(TOPIC,2)).contains(invalid);
            assertThat(metrics.get("portal.identidade.particoes.suspensas").gauge().value()).isEqualTo(3);
        } finally { second.stop(); }
    }
    @Test void shouldKeepOffsetAndRollbackWholeProvisioningOnInvitationPersistenceFailure() throws Exception {
        var person=UUID.randomUUID();long source;
        jdbc.execute("ALTER TABLE notificacoes_convite ADD CONSTRAINT ck_it_invitation CHECK(tentativas<0)");
        try {
            source=send(person,payload(person),0);
            await().atMost(Duration.ofSeconds(20)).until(()->store.suspensao(TOPIC,0).isPresent());
            assertThat(offset(0)).isLessThanOrEqualTo(source);assertThat(accounts(person)).isZero();
            for(var table:List.of("eventos_inbox","tokens_ativacao","notificacoes_convite","ocorrencias_kafka")) {assertThat(jdbc.queryForObject("SELECT count(*) FROM "+table,Long.class)).isZero();}
        } finally {jdbc.execute("ALTER TABLE notificacoes_convite DROP CONSTRAINT ck_it_invitation");}
        container().stop();assertThat(recovery.particao(0,pedido())).isEqualTo("CONCLUIDA");
        container().resumePartition(new TopicPartition(TOPIC,0));container().start();committed(source,0);
        assertThat(accounts(person)).isEqualTo(1);assertThat(jdbc.queryForObject("SELECT count(*) FROM tokens_ativacao",Long.class)).isEqualTo(1);
    }

}
