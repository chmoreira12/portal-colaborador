package br.com.portalcolaborador.identidade;

import java.time.Duration;
import java.nio.charset.StandardCharsets;
import java.util.*;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;
import br.com.portalcolaborador.identidade.provisionamento.ProvisionamentoContas;
import io.micrometer.core.instrument.MeterRegistry;
import io.micrometer.tracing.Tracer;
import org.apache.kafka.clients.admin.*;
import org.apache.kafka.clients.producer.ProducerRecord;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.apache.kafka.common.TopicPartition;
import org.junit.jupiter.api.*;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.boot.micrometer.tracing.test.autoconfigure.AutoConfigureTracing;
import org.springframework.boot.test.system.*;
import org.springframework.context.annotation.*;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.kafka.config.KafkaListenerEndpointRegistry;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.listener.MessageListenerContainer;
import org.springframework.test.context.ActiveProfiles;
import org.testcontainers.containers.Network;
import org.testcontainers.junit.jupiter.*;
import org.testcontainers.kafka.KafkaContainer;
import org.testcontainers.postgresql.PostgreSQLContainer;
import org.testcontainers.utility.MountableFile;
import static org.assertj.core.api.Assertions.*;
import static org.awaitility.Awaitility.await;

@SpringBootTest(properties={"spring.kafka.template.observation-enabled=true","spring.kafka.producer.properties.max.block.ms=3000"})
@ActiveProfiles("test")
@AutoConfigureTracing
@Import(KafkaConsumerIT.FaultConfiguration.class)
@Testcontainers
@ExtendWith(OutputCaptureExtension.class)
class KafkaConsumerIT {
    static final String TOPIC="portal.pessoas.cadastro.v1", GROUP="identidade-service-pessoas-v1";
    static final Network network=Network.newNetwork();
    @Container @ServiceConnection static final PostgreSQLContainer postgres=new PostgreSQLContainer("postgres:18.7")
            .withDatabaseName("identidade_db").withUsername("identidade_user").withPassword(UUID.randomUUID().toString());
    @Container @ServiceConnection static final KafkaContainer kafka=new KafkaContainer("apache/kafka:4.2.2")
            .withNetwork(network).withNetworkAliases("kafka").withListener("kafka:29092")
            .withEnv("KAFKA_HEAP_OPTS","-Xms256m -Xmx512m")
            .withCopyFileToContainer(MountableFile.forHostPath(java.nio.file.Path.of("../infrastructure/docker/kafka/init/01-create-topics.sh").toAbsolutePath().normalize()),"/tmp/topics.sh");
    @Autowired KafkaListenerEndpointRegistry registry;
    @Autowired KafkaTemplate<String,String> producer;
    @Autowired JdbcTemplate jdbc;
    @Autowired MeterRegistry metrics;
    @Autowired Tracer tracer;
    @Autowired PostCommitFixture fixture;
    @Autowired br.com.portalcolaborador.identidade.recuperacao.RecuperacaoOperacional recovery;
    @Autowired br.com.portalcolaborador.identidade.quarentena.QuarentenaStore quarantine;
    @Autowired br.com.portalcolaborador.identidade.quarentena.PublicadorDlt dlt;
    @BeforeAll static void provisionTopics() throws Exception { assertThat(kafka.execInContainer("/bin/bash","/tmp/topics.sh").getExitCode()).isZero(); }
    @AfterAll static void releaseNetwork() { kafka.stop();network.close(); }
    @AfterEach void cleanup() {
        registry.getListenerContainers().forEach(MessageListenerContainer::stop);
        jdbc.execute("ALTER TABLE contas DROP CONSTRAINT IF EXISTS ck_it_consumer_fault");
        jdbc.update("DELETE FROM auditoria_recuperacao");jdbc.update("DELETE FROM recuperacoes_kafka");jdbc.update("DELETE FROM incidentes_particao");jdbc.update("DELETE FROM particoes_suspensas");
        jdbc.update("DELETE FROM ocorrencias_kafka");jdbc.update("DELETE FROM quarentenas_pessoa");
        jdbc.update("DELETE FROM eventos_inbox");jdbc.update("DELETE FROM contas");jdbc.update("DELETE FROM restricoes_pessoa");jdbc.update("DELETE FROM protecoes_pessoa");
    }
    private long count(String table) {
        String query=switch(table) { case "contas" -> "SELECT count(*) FROM contas";case "eventos_inbox" -> "SELECT count(*) FROM eventos_inbox";default -> throw new IllegalArgumentException("Tabela de teste inválida."); };
        return jdbc.queryForObject(query,Long.class);
    }
    private long offset(String group,int partition) throws Exception {
        var admin=AdminClient.create(Map.of(AdminClientConfig.BOOTSTRAP_SERVERS_CONFIG,kafka.getBootstrapServers(),
                AdminClientConfig.REQUEST_TIMEOUT_MS_CONFIG,5000,AdminClientConfig.DEFAULT_API_TIMEOUT_MS_CONFIG,10000));
        try {
            var value=admin.listConsumerGroupOffsets(group).partitionsToOffsetAndMetadata().get(10,TimeUnit.SECONDS).get(new TopicPartition(TOPIC,partition));
            return value==null?-1:value.offset();
        } catch(java.util.concurrent.ExecutionException ex) {
            if(ex.getCause() instanceof org.apache.kafka.common.errors.GroupIdNotFoundException) { return -1; }
            throw ex;
        } finally { admin.close(Duration.ofSeconds(5)); }
    }
    private long send(String key,String value,int partition) throws Exception {
        return producer.send(new ProducerRecord<>(TOPIC,partition,key,value)).get(15,TimeUnit.SECONDS).getRecordMetadata().offset();
    }
    private void stopped(MessageListenerContainer container) {
        await().atMost(Duration.ofSeconds(25)).until(()->!container.isRunning()
                && (container.getAssignedPartitions()==null || container.getAssignedPartitions().isEmpty()));
    }
    @Test void shouldCommitBeforeOffsetStopOnRealFailureAndRecoverWithoutDuplicateEffects(CapturedOutput logs) throws Exception {
        var container=registry.getListenerContainer("pessoas-cadastro");assertThat(container).isNotNull();container.start();
        await().atMost(Duration.ofSeconds(30)).until(()->container.getAssignedPartitions()!=null && container.getAssignedPartitions().size()==3);
        var pessoa=UUID.randomUUID();var payload=EventosTeste.evento(UUID.randomUUID(),pessoa,"GERENTE","safe@empresa.example.com","ATIVO");
        long first=send(pessoa.toString(),payload,0);
        await().atMost(Duration.ofSeconds(20)).untilAsserted(()->{assertThat(count("contas")).isEqualTo(1);assertThat(offset(GROUP,0)).isGreaterThan(first);});
        long duplicate=send(pessoa.toString(),payload,0);
        await().atMost(Duration.ofSeconds(20)).untilAsserted(()->{
            assertThat(offset(GROUP,0)).isGreaterThan(duplicate);assertThat(count("contas")).isEqualTo(1);assertThat(count("eventos_inbox")).isEqualTo(1);
            assertThat(metrics.counter("portal.identidade.eventos.duplicados").count()).isEqualTo(1);
        });
        jdbc.execute("ALTER TABLE contas ADD CONSTRAINT ck_it_consumer_fault CHECK(email_corporativo <> 'private@empresa.example.com')");
        var failPerson=UUID.randomUUID();var failure=EventosTeste.evento(UUID.randomUUID(),failPerson,"COLABORADOR","private@empresa.example.com","INATIVO");
        var span=tracer.nextSpan().name("consumer-fault-test").start();String trace=span.context().traceId();long failed;
        try(var scope=tracer.withSpan(span)) { failed=send(failPerson.toString(),failure,0); }
        finally { span.end(); }
        await().atMost(Duration.ofSeconds(30)).untilAsserted(()->{
            assertThat(quarantine.buscar(TOPIC,0,failed)).isPresent();
            assertThat(quarantine.buscar(TOPIC,0,failed).orElseThrow().dlt()).isEqualTo("CONFIRMADA");
            assertThat(offset(GROUP,0)).isGreaterThan(failed);
        });
        assertThat(container.isRunning()).isTrue();assertThat(count("contas")).isEqualTo(1);assertThat(count("eventos_inbox")).isEqualTo(1);
        assertThat(logs.getAll()).contains("KAFKA_CONSUMO_INTERROMPIDO","PERSISTENCIA_FALHOU",trace).doesNotContain("private@empresa.example.com");
        // O trace deve chegar ao listener, não apenas aparecer nos logs do produtor de teste.
        assertThat(logs.getAll().lines().filter(line->line.contains("\"logger\":\"br.com.portalcolaborador.identidade.kafka.CadastroListener\"")
                && line.contains("KAFKA_CONSUMO_INTERROMPIDO codigo=PERSISTENCIA_FALHOU")).toList())
                .anySatisfy(line->assertThat(line).contains("\"traceId\":\""+trace+"\"","\"spanId\":\""));
        jdbc.execute("ALTER TABLE contas DROP CONSTRAINT ck_it_consumer_fault");
        assertThat(recovery.pessoa(failPerson,new br.com.portalcolaborador.identidade.recuperacao.PedidoRecuperacao(UUID.randomUUID(),"iam:operador",
            br.com.portalcolaborador.identidade.recuperacao.PedidoRecuperacao.Motivo.INFRAESTRUTURA_RESTAURADA))).isEqualTo("CONCLUIDA");
        await().atMost(Duration.ofSeconds(25)).untilAsserted(()->{assertThat(count("contas")).isEqualTo(2);assertThat(offset(GROUP,0)).isGreaterThan(failed);});
        assertThat(jdbc.queryForObject("SELECT estado_ativacao FROM contas WHERE pessoa_id=?",String.class,failPerson)).isEqualTo("PENDENTE_ATIVACAO");
        assertThat(jdbc.queryForObject("SELECT situacao_cadastral FROM contas WHERE pessoa_id=?",String.class,failPerson)).isEqualTo("INATIVO");
        container.stop();

        // Falha real na janela pós-commit/pre-offset, injetada somente em listener de teste.
        var post=registry.getListenerContainer("post-commit-fixture");post.start();
        await().atMost(Duration.ofSeconds(25)).until(()->post.getAssignedPartitions()!=null && !post.getAssignedPartitions().isEmpty());
        var another=UUID.randomUUID();var event=EventosTeste.evento(UUID.randomUUID(),another,"GERENTE","postcommit@empresa.example.com","ATIVO");
        long unacknowledged=send(another.toString(),event,1);
        assertThat(fixture.committed.await(10,TimeUnit.SECONDS)).isTrue();
        assertThat(count("contas")).isEqualTo(3);assertThat(count("eventos_inbox")).isEqualTo(3);
        assertThat(offset("identity-post-commit-test",1)).isLessThanOrEqualTo(unacknowledged);
        fixture.release.countDown();
        await().atMost(Duration.ofSeconds(25)).untilAsserted(()->{
            assertThat(offset("identity-post-commit-test",1)).isGreaterThan(unacknowledged);assertThat(fixture.duplicated.get()).isTrue();
        });
        assertThat(count("contas")).isEqualTo(3);assertThat(count("eventos_inbox")).isEqualTo(3);post.stop();
        metrics.getMeters().stream().filter(m->m.getId().getName().startsWith("portal.identidade"))
                .forEach(m->assertThat(m.getId().getTags()).isEmpty());

        // Outro grupo manual somente na partição2 testa chave incompatível sem consumir poison pills prévios.
        var invalid=registry.getListenerContainer("invalid-key-fixture");invalid.start();
        await().atMost(Duration.ofSeconds(25)).until(()->invalid.getAssignedPartitions()!=null && !invalid.getAssignedPartitions().isEmpty());
        var absent=UUID.randomUUID();long wrongKey=send(UUID.randomUUID().toString(),EventosTeste.evento(UUID.randomUUID(),absent,"GERENTE","key@empresa.example.com","ATIVO"),2);
        await().atMost(Duration.ofSeconds(25)).until(()->invalid.isPartitionPaused(new TopicPartition(TOPIC,2)));
        assertThat(quarantine.suspensao(TOPIC,2)).contains(wrongKey);
        assertThat(offset("identity-invalid-key-test",2)).isLessThanOrEqualTo(wrongKey);
        assertThat(count("contas")).isEqualTo(3);assertThat(count("eventos_inbox")).isEqualTo(3);
    }
    @Test void shouldPublishOnlySanitizedMetadataAndConfirmRealDltAck() throws Exception {
        var person=UUID.randomUUID();var raw=EventosTeste.evento(UUID.randomUUID(),person,"GERENTE","private-dlt@empresa.example.com","ATIVO");
        var original=new ConsumerRecord<String,String>(TOPIC,0,500,person.toString(),raw);
        original.headers().add("Authorization","private-token".getBytes(StandardCharsets.UTF_8));
        var event=quarantine.registrar(original,"CONTRATO_INVALIDO");dlt.publicar(event);
        assertThat(quarantine.buscar(event.id()).dlt()).isEqualTo("CONFIRMADA");
        var consumer=new org.apache.kafka.clients.consumer.KafkaConsumer<String,String>(Map.of(
            org.apache.kafka.clients.consumer.ConsumerConfig.BOOTSTRAP_SERVERS_CONFIG,kafka.getBootstrapServers(),
            org.apache.kafka.clients.consumer.ConsumerConfig.ENABLE_AUTO_COMMIT_CONFIG,false,
            org.apache.kafka.clients.consumer.ConsumerConfig.KEY_DESERIALIZER_CLASS_CONFIG,org.apache.kafka.common.serialization.StringDeserializer.class,
            org.apache.kafka.clients.consumer.ConsumerConfig.VALUE_DESERIALIZER_CLASS_CONFIG,org.apache.kafka.common.serialization.StringDeserializer.class,
            org.apache.kafka.clients.consumer.ConsumerConfig.REQUEST_TIMEOUT_MS_CONFIG,5000,
            org.apache.kafka.clients.consumer.ConsumerConfig.DEFAULT_API_TIMEOUT_MS_CONFIG,10000));
        try {
            var partition=new TopicPartition(TOPIC+".dlt",0);consumer.assign(java.util.List.of(partition));consumer.seekToBeginning(java.util.List.of(partition));
            await().atMost(Duration.ofSeconds(15)).untilAsserted(()->{
                var found=java.util.stream.StreamSupport.stream(consumer.poll(Duration.ofMillis(500)).spliterator(),false)
                    .filter(r->r.value().contains(event.id().toString())).findFirst();
                assertThat(found).isPresent();var record=found.orElseThrow();
                assertThat(record.value()).doesNotContain("private-dlt@","private-token","payload","stack","SQL");
                assertThat(record.key()).isEqualTo(person.toString());
                for(var header:record.headers()) { assertThat(header.key()).isIn("traceparent","tracestate"); }
            });
        } finally { consumer.close(org.apache.kafka.clients.consumer.CloseOptions.timeout(Duration.ofSeconds(5))); }
        assertThat(count("contas")).isZero();assertThat(count("eventos_inbox")).isZero();
    }
    @TestConfiguration(proxyBeanMethods=false)
    static class FaultConfiguration {
        @Bean PostCommitFixture postCommitFixture(ProvisionamentoContas service) { return new PostCommitFixture(service); }
    }
    static class PostCommitFixture {
        private final java.util.concurrent.CountDownLatch committed=new java.util.concurrent.CountDownLatch(1),release=new java.util.concurrent.CountDownLatch(1);
        private final ProvisionamentoContas service;private final AtomicBoolean failOnce=new AtomicBoolean(true),duplicated=new AtomicBoolean();
        PostCommitFixture(ProvisionamentoContas service) { this.service=service; }
        @KafkaListener(id="post-commit-fixture",groupId="identity-post-commit-test",autoStartup="false",
                topicPartitions=@org.springframework.kafka.annotation.TopicPartition(topic=TOPIC,partitions="1"))
        public void afterCommit(ConsumerRecord<String,String> record) {
            var result=service.processarKafka(record.key(),record.value());duplicated.set(result.duplicado());
            if(failOnce.getAndSet(false)) {
                committed.countDown();
                try { if(!release.await(10,TimeUnit.SECONDS)) { throw new IllegalStateException("TESTE_TIMEOUT"); } }
                catch(InterruptedException ex) { Thread.currentThread().interrupt();throw new IllegalStateException("TESTE_INTERROMPIDO"); }
                throw new br.com.portalcolaborador.identidade.kafka.FalhaConsumo(br.com.portalcolaborador.identidade.kafka.FalhaConsumo.Tipo.TRANSITORIA,"FALHA_TESTE_APOS_COMMIT");
            }
        }
        @KafkaListener(id="invalid-key-fixture",groupId="identity-invalid-key-test",autoStartup="false",
                topicPartitions=@org.springframework.kafka.annotation.TopicPartition(topic=TOPIC,partitions="2"))
        public void invalidKey(ConsumerRecord<String,String> record) {
            // Usar núcleo real, mas sanitizar como o listener produtivo.
            try { service.processarKafka(record.key(),record.value()); }
            catch(RuntimeException ex) { throw new br.com.portalcolaborador.identidade.kafka.FalhaConsumo(br.com.portalcolaborador.identidade.kafka.FalhaConsumo.Tipo.SUSPENSA,"CHAVE_INVALIDA"); }
        }
    }
}
