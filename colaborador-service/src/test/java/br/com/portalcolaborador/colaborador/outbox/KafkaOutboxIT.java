package br.com.portalcolaborador.colaborador.outbox;

import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.LocalDate;
import java.util.*;
import java.util.concurrent.*;
import javax.sql.DataSource;
import br.com.portalcolaborador.colaborador.application.ComandosCadastrais;
import br.com.portalcolaborador.colaborador.idempotencia.*;
import br.com.portalcolaborador.colaborador.pessoa.dto.*;
import br.com.portalcolaborador.colaborador.pessoa.entity.SituacaoPessoa;
import br.com.portalcolaborador.colaborador.setor.dto.SetorCreateRequest;
import br.com.portalcolaborador.colaborador.setor.entity.SituacaoSetor;
import io.micrometer.core.instrument.MeterRegistry;
import io.micrometer.tracing.Tracer;
import org.apache.kafka.clients.consumer.*;
import org.apache.kafka.common.serialization.StringDeserializer;
import org.flywaydb.core.Flyway;
import org.junit.jupiter.api.*;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.boot.micrometer.tracing.test.autoconfigure.AutoConfigureTracing;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;
import org.testcontainers.containers.Network;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.kafka.KafkaContainer;
import org.testcontainers.postgresql.PostgreSQLContainer;
import org.testcontainers.utility.MountableFile;
import tools.jackson.databind.json.JsonMapper;
import static org.assertj.core.api.Assertions.*;

/** Broker e PostgreSQL reais; scheduler desligado, nenhuma dependência do Compose. */
@SpringBootTest
@ActiveProfiles("test")
@AutoConfigureTracing
@Testcontainers
@ExtendWith(OutputCaptureExtension.class)
class KafkaOutboxIT {
    static final Network network = Network.newNetwork();
    @Container @ServiceConnection static final PostgreSQLContainer postgres = new PostgreSQLContainer("postgres:18.7");
    @Container @ServiceConnection static final KafkaContainer kafka = new KafkaContainer("apache/kafka:4.2.2")
            .withNetwork(network).withNetworkAliases("kafka").withListener("kafka:29092")
            .withEnv("KAFKA_HEAP_OPTS", "-Xms256m -Xmx512m")
            .withCopyFileToContainer(MountableFile.forHostPath(java.nio.file.Path.of("../infrastructure/docker/kafka/init/01-create-topics.sh")
                    .toAbsolutePath().normalize()), "/tmp/create-topics.sh");
    @Autowired ComandosCadastrais comandos;
    @Autowired AquisicoesOutbox claims;
    @Autowired PublicadorOutbox publisher;
    @Autowired PollingOutbox polling;
    @Autowired ContratoCadastro contrato;
    @Autowired OutboxProperties properties;
    @Autowired BackoffOutbox backoff;
    @Autowired LimpezaIdempotencia limpeza;
    @Autowired KafkaTemplate<String,String> template;
    @Autowired JdbcTemplate jdbc;
    @Autowired MeterRegistry metrics;
    @Autowired MetricasOutbox metricasOutbox;
    @Autowired Tracer tracer;
    @Autowired org.springframework.boot.availability.ApplicationAvailability availability;
    @Autowired DataSource dataSource;
    @Autowired PlatformTransactionManager transactions;
    private final JsonMapper json = JsonMapper.builder().build();
    private final UUID ator = UUID.randomUUID();
    @BeforeAll static void topics() throws Exception {
        var provisioned = kafka.execInContainer("/bin/bash", "/tmp/create-topics.sh");
        assertThat(provisioned.getExitCode()).as("script de tópicos existente").isZero();
    }
    @AfterAll static void closeNetwork() { kafka.stop(); network.close(); }
    @BeforeEach @AfterEach void clean() {
        jdbc.execute("DROP TRIGGER IF EXISTS trg_it_confirm ON eventos_outbox");
        jdbc.execute("DROP FUNCTION IF EXISTS it_reject_confirm()");
        jdbc.update("DELETE FROM comandos_idempotentes");jdbc.update("DELETE FROM eventos_outbox");
        jdbc.update("DELETE FROM pessoas");jdbc.update("DELETE FROM setores");
    }
    private GerenteCreateRequest input() {
        return new GerenteCreateRequest("Pessoa sintética","52998224725","privado@empresa.example.com","PRIVADO_001",
                "Cargo",null,LocalDate.of(2026,1,15),"+5511987654321",SituacaoPessoa.ATIVO);
    }
    private PessoaResponse register() { return comandos.cadastrarGerente(new ContextoComando(ator,UUID.randomUUID()),input()); }
    private AquisicaoOutbox acquire() { return claims.adquirir().orElseThrow(); }
    private String state(UUID id) { return jdbc.queryForObject("SELECT estado FROM eventos_outbox WHERE event_id=?",String.class,id); }
    private void expire(AquisicaoOutbox claim) {
        jdbc.update("UPDATE eventos_outbox SET lease_expira_em=statement_timestamp()-interval '1 second' WHERE event_id=?",claim.eventId());
    }
    private void eligible(AquisicaoOutbox claim) {
        jdbc.update("UPDATE eventos_outbox SET proxima_tentativa=statement_timestamp()-interval '1 second' WHERE event_id=?",claim.eventId());
    }
    private KafkaConsumer<String,String> consumer() {
        return new KafkaConsumer<>(Map.of(ConsumerConfig.BOOTSTRAP_SERVERS_CONFIG,kafka.getBootstrapServers(),
                ConsumerConfig.GROUP_ID_CONFIG,"inspection-"+UUID.randomUUID(),ConsumerConfig.AUTO_OFFSET_RESET_CONFIG,"earliest",
                ConsumerConfig.ENABLE_AUTO_COMMIT_CONFIG,false,ConsumerConfig.KEY_DESERIALIZER_CLASS_CONFIG,StringDeserializer.class,
                ConsumerConfig.VALUE_DESERIALIZER_CLASS_CONFIG,StringDeserializer.class));
    }
    private List<ConsumerRecord<String,String>> messages(UUID id,int expected) {
        try (var consumer = consumer()) {
            consumer.subscribe(List.of(PublicadorOutbox.TOPICO));
            var records = new ArrayList<ConsumerRecord<String,String>>();
            long deadline=System.nanoTime()+Duration.ofSeconds(25).toNanos();
            while(records.size()<expected && System.nanoTime()<deadline) {
                for(var record:consumer.poll(Duration.ofMillis(500))) {
                    if(json.readTree(record.value()).path("eventId").asText().equals(id.toString())) { records.add(record); }
                }
            }
            assertThat(records).hasSizeGreaterThanOrEqualTo(expected);return records;
        }
    }
    @Test void shouldPublishPersistedSnapshotOnlyAfterAckWithRealW3cContext() {
        var person=register();var claim=acquire();
        assertThat(state(claim.eventId())).isEqualTo("EM_ENVIO");
        jdbc.update("UPDATE pessoas SET nome='Nome posterior',email_corporativo='posterior@empresa.example.com' WHERE id=?",person.id());
        var span=tracer.nextSpan().name("outbox-integration").start();
        String traceId=span.context().traceId();
        try(var scope=tracer.withSpan(span)) {
            assertThat(publisher.publicar(claim)).isEqualTo(PublicadorOutbox.Resultado.CONFIRMADO);
        } finally { span.end(); }
        assertThat(state(claim.eventId())).isEqualTo("PUBLICADO");
        var message=messages(claim.eventId(),1).getFirst();contrato.validar(message.value());
        assertThat(message.key()).isEqualTo(person.id().toString());assertThat(message.value()).isEqualTo(claim.payload());
        assertThat(message.value()).contains("privado@empresa.example.com").doesNotContain("posterior@","52998224725","PRIVADO_001","5511987654321");
        var trace=message.headers().lastHeader("traceparent");assertThat(trace).isNotNull();
        assertThat(new String(trace.value(),StandardCharsets.UTF_8)).contains(traceId);
        assertThat(message.headers().lastHeader("Authorization")).isNull();assertThat(message.headers().lastHeader("baggage")).isNull();
        assertThat(message.headers().lastHeader("Cookie")).isNull();
    }
    @Test void shouldClaimExactlyOnceAcrossIndependentWorkersAndRecoverExpiredLeaseWithFencing() throws Exception {
        register();var start=new CyclicBarrier(2);var pool=Executors.newFixedThreadPool(2);
        try {
            var first=pool.submit(() -> { start.await(10,TimeUnit.SECONDS);return claims.adquirir(); });
            var second=pool.submit(() -> { start.await(10,TimeUnit.SECONDS);return claims.adquirir(); });
            var acquired=List.of(first.get(15,TimeUnit.SECONDS),second.get(15,TimeUnit.SECONDS));
            assertThat(acquired.stream().filter(Optional::isPresent)).hasSize(1);
            var old=acquired.stream().flatMap(Optional::stream).findFirst().orElseThrow();
            expire(old);var current=acquire();assertThat(current.token()).isNotEqualTo(old.token());assertThat(current.recuperada()).isTrue();
            assertThat(claims.confirmar(old)).isFalse();assertThat(claims.falhar(old,"ACK_INCERTO",Duration.ofSeconds(1))).isFalse();
            assertThat(publisher.publicar(old)).isEqualTo(PublicadorOutbox.Resultado.SEM_LEASE);
            assertThat(publisher.publicar(current)).isEqualTo(PublicadorOutbox.Resultado.CONFIRMADO);
        } finally { pool.shutdownNow();assertThat(pool.awaitTermination(10,TimeUnit.SECONDS)).isTrue(); }
    }
    @Test void shouldSkipDatabaseRowLockedByAnotherTransactionWithoutWaiting() throws Exception {
        register();var locked=new CountDownLatch(1);var release=new CountDownLatch(1);var pool=Executors.newSingleThreadExecutor();
        try {
            var future=pool.submit(() -> new TransactionTemplate(transactions).execute(status -> {
                jdbc.queryForList("SELECT event_id FROM eventos_outbox FOR UPDATE");locked.countDown();
                try { if(!release.await(10,TimeUnit.SECONDS)) { throw new IllegalStateException("test timeout"); } }
                catch(InterruptedException ex) { Thread.currentThread().interrupt();throw new IllegalStateException("interrupted"); }
                return true;
            }));
            assertThat(locked.await(10,TimeUnit.SECONDS)).isTrue();assertThat(claims.adquirir()).isEmpty();
            release.countDown();assertThat(future.get(15,TimeUnit.SECONDS)).isTrue();assertThat(claims.adquirir()).isPresent();
        } finally { release.countDown();pool.shutdownNow();assertThat(pool.awaitTermination(10,TimeUnit.SECONDS)).isTrue(); }
    }
    @Test void shouldRespectBackoffAndKeepEventAfterManyFailures() {
        register();var claim=acquire();
        assertThat(claims.falhar(claim,"ACK_INCERTO",Duration.ofSeconds(60))).isTrue();assertThat(claims.adquirir()).isEmpty();
        for(int i=0;i<12;i++) { eligible(claim);claim=acquire();assertThat(claims.falhar(claim,"KAFKA_INDISPONIVEL",Duration.ofSeconds(1))).isTrue(); }
        assertThat(state(claim.eventId())).isEqualTo("PENDENTE");
        assertThat(jdbc.queryForObject("SELECT tentativas FROM eventos_outbox WHERE event_id=?",Long.class,claim.eventId())).isEqualTo(13L);
        eligible(claim);assertThat(publisher.publicar(acquire())).isEqualTo(PublicadorOutbox.Resultado.CONFIRMADO);
    }
    @Test void shouldRetainAndAlertInvalidLegacyEventWithoutPublishingOrLeakingPersonalData(CapturedOutput output) {
        register();var claim=acquire();
        // Trigger/migration não são alterados: criar legado por cadastro direto de fixture com e-mail incompatível.
        jdbc.update("DELETE FROM comandos_idempotentes");jdbc.update("DELETE FROM eventos_outbox");
        jdbc.update("UPDATE pessoas SET email_corporativo='privado@empresa.example' WHERE id=?",claim.pessoaId());
        var payload=(tools.jackson.databind.node.ObjectNode)json.readTree(claim.payload());
        ((tools.jackson.databind.node.ObjectNode)payload.get("data")).put("emailCorporativo","privado@empresa.example");
        jdbc.update("INSERT INTO eventos_outbox(event_id,pessoa_id,versao_integracao,ocorrido_em,registrado_em,payload) "
                + "SELECT ?,id,1,criado_em,statement_timestamp(),?::jsonb FROM pessoas WHERE id=?",claim.eventId(),payload.toString(),claim.pessoaId());
        // Isolar somente o limitador de alertas; reutilizar as dependências reais do Spring.
        var legacyPolling=new PollingOutbox(claims,publisher,properties,backoff,metricasOutbox,limpeza);
        assertThat(legacyPolling.processar()).isEqualTo(1);assertThat(state(claim.eventId())).isEqualTo("PENDENTE");
        assertThat(jdbc.queryForObject("SELECT ultima_falha FROM eventos_outbox WHERE event_id=?",String.class,claim.eventId())).isEqualTo("CONTRATO_INVALIDO");
        assertThat(output.getAll()).contains("OUTBOX_CONTRATO_INVALIDO").doesNotContain("privado@empresa.example","52998224725","PRIVADO_001","5511987654321");
        assertThat(claims.adquirir()).isEmpty();
        assertThat(jdbc.queryForObject("SELECT count(*) FROM eventos_outbox WHERE estado <> 'PUBLICADO'",Long.class)).isEqualTo(1);
    }
    @Test void shouldAllowRegistrationWhileRealBrokerIsUnavailableAndPublishAfterRecovery(CapturedOutput output) throws Exception {
        // Inicializar produtor/metadados antes da falha real de rede/broker.
        register();assertThat(publisher.publicar(acquire())).isEqualTo(PublicadorOutbox.Resultado.CONFIRMADO);
        clean();
        AquisicaoOutbox failed;
        kafka.getDockerClient().pauseContainerCmd(kafka.getContainerId()).exec();
        try {
            var person=register();failed=acquire();assertThat(person.id()).isNotNull();
            assertThat(availability.getLivenessState()).isEqualTo(org.springframework.boot.availability.LivenessState.CORRECT);
            assertThat(publisher.publicar(failed)).isIn(PublicadorOutbox.Resultado.KAFKA_INDISPONIVEL,PublicadorOutbox.Resultado.ACK_INCERTO);
            assertThat(state(failed.eventId())).isEqualTo("EM_ENVIO");
            assertThat(claims.falhar(failed,"ACK_INCERTO",Duration.ofSeconds(1))).isTrue();
            assertThat(output.getAll()).doesNotContain("privado@empresa.example.com","52998224725","PRIVADO_001","5511987654321");
        } finally { kafka.getDockerClient().unpauseContainerCmd(kafka.getContainerId()).exec(); }
        eligible(failed);assertThat(publisher.publicar(acquire())).isEqualTo(PublicadorOutbox.Resultado.CONFIRMADO);
        var received=messages(failed.eventId(),1);assertThat(json.readTree(received.getFirst().value()).path("aggregateVersion").asLong()).isEqualTo(1);
    }
    @Test void shouldRepublishSameIdentityAfterRealDatabaseFailureFollowingAck() {
        register();var first=acquire();
        jdbc.execute("CREATE FUNCTION it_reject_confirm() RETURNS trigger LANGUAGE plpgsql AS $$ BEGIN IF NEW.estado='PUBLICADO' THEN RAISE EXCEPTION 'it fault' USING ERRCODE='23514'; END IF; RETURN NEW; END $$");
        jdbc.execute("CREATE TRIGGER trg_it_confirm BEFORE UPDATE ON eventos_outbox FOR EACH ROW EXECUTE FUNCTION it_reject_confirm()");
        try {
            assertThat(publisher.publicar(first)).isEqualTo(PublicadorOutbox.Resultado.CONFIRMACAO_FALHOU);
            assertThat(state(first.eventId())).isEqualTo("EM_ENVIO");messages(first.eventId(),1);
        } finally { jdbc.execute("DROP TRIGGER trg_it_confirm ON eventos_outbox");jdbc.execute("DROP FUNCTION it_reject_confirm()"); }
        expire(first);var second=acquire();assertThat(second.eventId()).isEqualTo(first.eventId());
        assertThat(second.versaoIntegracao()).isEqualTo(first.versaoIntegracao());
        assertThat(publisher.publicar(second)).isEqualTo(PublicadorOutbox.Resultado.CONFIRMADO);
        var copies=messages(first.eventId(),2);
        assertThat(copies).extracting(ConsumerRecord::value).containsOnly(first.payload());
        assertThat(copies).extracting(ConsumerRecord::partition).containsOnly(copies.getFirst().partition());
        assertThat(copies.stream().map(ConsumerRecord::offset).toList()).isSorted();
    }
    @Test void shouldRollbackBusinessWithoutAnyPublishableEventOrOrphanKey() {
        var context=new ContextoComando(ator,UUID.randomUUID());
        jdbc.execute("ALTER TABLE eventos_outbox ADD CONSTRAINT ck_it_outbox_registration CHECK (payload->'data'->>'emailCorporativo' <> 'privado@empresa.example.com')");
        try { assertThatThrownBy(() -> comandos.cadastrarGerente(context,input())).isInstanceOf(RuntimeException.class); }
        finally { jdbc.execute("ALTER TABLE eventos_outbox DROP CONSTRAINT ck_it_outbox_registration"); }
        assertThat(jdbc.queryForObject("SELECT count(*) FROM pessoas",Long.class)).isZero();
        assertThat(jdbc.queryForObject("SELECT count(*) FROM comandos_idempotentes",Long.class)).isZero();assertThat(claims.adquirir()).isEmpty();
        assertThat(comandos.cadastrarGerente(context,input()).id()).isNotNull();
    }
    @Test void shouldProtectAllUnpublishedStatesAndCleanOnlyExpiredConfirmedEventsAndResults() {
        register();var claim=acquire();
        jdbc.update("UPDATE comandos_idempotentes SET concluido_em=statement_timestamp()-interval '9 days',expira_em=statement_timestamp()-interval '1 second'");
        assertThat(limpeza.limparLote(100)).isZero();assertThat(claims.limparPublicados(100)).isZero();
        assertThat(claims.falhar(claim,"ACK_INCERTO",Duration.ofSeconds(1))).isTrue();assertThat(limpeza.limparLote(100)).isZero();
        eligible(claim);assertThat(publisher.publicar(acquire())).isEqualTo(PublicadorOutbox.Resultado.CONFIRMADO);
        assertThat(claims.limparPublicados(100)).isZero();
        jdbc.update("UPDATE eventos_outbox SET publicado_em=statement_timestamp()-interval '8 days'");
        assertThat(claims.limparPublicados(1)).isEqualTo(1);assertThat(limpeza.limparLote(100)).isEqualTo(1);
    }
    @Test void shouldUpdateLowCardinalityMetricsAndProcessThroughExplicitPolling() {
        register();double before=metrics.counter("portal.outbox.confirmadas").count();
        assertThat(polling.processar()).isEqualTo(1);assertThat(metrics.counter("portal.outbox.confirmadas").count()).isEqualTo(before+1);
        assertThat(metrics.get("portal.outbox.pendentes").gauge().value()).isZero();
        metrics.getMeters().stream().filter(m->m.getId().getName().startsWith("portal.outbox"))
                .forEach(m->assertThat(m.getId().getTags()).isEmpty());
        assertThat(jdbc.queryForObject("SELECT count(*) FROM eventos_outbox WHERE estado='PUBLICADO'",Long.class)).isEqualTo(1);
    }
    @Test void shouldKeepSectorAndNonSensitiveUpdateWithoutAdditionalEvents() {
        var sector=comandos.cadastrarSetor(new ContextoComando(ator,UUID.randomUUID()),new SetorCreateRequest("Setor","SYNTH",null,SituacaoSetor.ATIVO));
        assertThat(claims.adquirir()).isEmpty();var person=register();
        comandos.atualizarGerente(new ContextoComando(ator,UUID.randomUUID()),person.id(),person.versao(),
                new GerenteDadosNaoSensiveisRequest("Nome alterado","Cargo",sector.id(),LocalDate.of(2026,1,15),null));
        assertThat(jdbc.queryForObject("SELECT count(*) FROM eventos_outbox",Long.class)).isEqualTo(1);
        assertThat(jdbc.queryForObject("SELECT versao_integracao FROM pessoas WHERE id=?",Long.class,person.id())).isEqualTo(1);
    }
    @Test void shouldCountActualLeaseRecoveryAndRetryWithoutIdentifiersAsMetricLabels() {
        register();var abandoned=acquire();expire(abandoned);
        double recoveries=metrics.counter("portal.outbox.leases.recuperados").count();
        double retries=metrics.counter("portal.outbox.retentativas").count();
        assertThat(polling.processar()).isEqualTo(1);
        assertThat(metrics.counter("portal.outbox.leases.recuperados").count()).isEqualTo(recoveries+1);
        assertThat(metrics.counter("portal.outbox.retentativas").count()).isEqualTo(retries+1);
        assertThat(state(abandoned.eventId())).isEqualTo("PUBLICADO");
    }
    @Test void shouldNeverSendWhilePostgresqlTransactionIsOpen() {
        register();var claim=acquire();
        assertThatThrownBy(() -> new TransactionTemplate(transactions).execute(status -> publisher.publicar(claim)))
                .isInstanceOf(org.springframework.transaction.IllegalTransactionStateException.class);
        assertThat(state(claim.eventId())).isEqualTo("EM_ENVIO");
    }
    @Test void shouldCoordinateConcurrentRetentionWithoutDeletingUnconfirmedEvents() throws Exception {
        register();var claim=acquire();assertThat(publisher.publicar(claim)).isEqualTo(PublicadorOutbox.Resultado.CONFIRMADO);
        jdbc.update("UPDATE eventos_outbox SET publicado_em=statement_timestamp()-interval '8 days'");
        var barrier=new CyclicBarrier(2);var pool=Executors.newFixedThreadPool(2);
        try {
            var first=pool.submit(() -> { barrier.await(10,TimeUnit.SECONDS);return claims.limparPublicados(1); });
            var second=pool.submit(() -> { barrier.await(10,TimeUnit.SECONDS);return claims.limparPublicados(1); });
            assertThat(first.get(15,TimeUnit.SECONDS)+second.get(15,TimeUnit.SECONDS)).isEqualTo(1);
        } finally { pool.shutdownNow();assertThat(pool.awaitTermination(10,TimeUnit.SECONDS)).isTrue(); }
    }
    @Test void shouldMigrateV4ToV5PreservingSectorPersonAndOriginalOutboxPayload() {
        var sector=comandos.cadastrarSetor(new ContextoComando(ator,UUID.randomUUID()),new SetorCreateRequest("Anterior","UPGRADE",null,SituacaoSetor.ATIVO));
        var person=register();jdbc.update("UPDATE pessoas SET setor_id=? WHERE id=?",sector.id(),person.id());
        var claim=acquire();var schema="upgrade_"+UUID.randomUUID().toString().replace("-","");
        try {
            Flyway.configure().dataSource(dataSource).schemas(schema).defaultSchema(schema).locations("classpath:db/migration").target("4").load().migrate();
            jdbc.update("INSERT INTO "+schema+".setores SELECT * FROM public.setores WHERE id=?",sector.id());
            jdbc.update("INSERT INTO "+schema+".pessoas SELECT * FROM public.pessoas WHERE id=?",person.id());
            jdbc.update("INSERT INTO "+schema+".eventos_outbox(event_id,pessoa_id,versao_integracao,ocorrido_em,registrado_em,payload,estado) "
                    +"SELECT event_id,pessoa_id,versao_integracao,ocorrido_em,registrado_em,payload,'PENDENTE' FROM public.eventos_outbox WHERE event_id=?",claim.eventId());
            var upgraded=Flyway.configure().dataSource(dataSource).schemas(schema).defaultSchema(schema).locations("classpath:db/migration").target("5").load();upgraded.migrate();
            assertThat(Arrays.stream(upgraded.info().applied()).filter(i->i.getVersion()!=null).map(i->i.getVersion().getVersion()).toList()).containsExactly("1","2","3","4","5");
            assertThat(jdbc.queryForObject("SELECT payload::text FROM "+schema+".eventos_outbox WHERE event_id=?",String.class,claim.eventId())).isEqualTo(claim.payload());
            assertThat(jdbc.queryForObject("SELECT estado FROM "+schema+".eventos_outbox",String.class)).isEqualTo("PENDENTE");
            assertThat(jdbc.queryForObject("SELECT tentativas FROM "+schema+".eventos_outbox",Long.class)).isZero();
            assertThat(jdbc.queryForObject("SELECT setor_id FROM "+schema+".pessoas WHERE id=?",UUID.class,person.id())).isEqualTo(sector.id());
            assertThat(jdbc.queryForObject("SELECT sigla FROM "+schema+".setores WHERE id=?",String.class,sector.id())).isEqualTo("UPGRADE");
        } finally { jdbc.execute("DROP SCHEMA IF EXISTS "+schema+" CASCADE"); }
    }
}
