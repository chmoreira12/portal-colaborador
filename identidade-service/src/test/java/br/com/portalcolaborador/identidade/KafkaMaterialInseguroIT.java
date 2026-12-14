package br.com.portalcolaborador.identidade;
import java.time.Duration;
import java.util.*;
import java.util.concurrent.TimeUnit;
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
import org.testcontainers.containers.Network;
import org.testcontainers.junit.jupiter.*;
import org.testcontainers.kafka.KafkaContainer;
import org.testcontainers.postgresql.PostgreSQLContainer;
import org.testcontainers.utility.MountableFile;
import br.com.portalcolaborador.identidade.kafka.CadastroListener;
import br.com.portalcolaborador.identidade.quarentena.*;
import br.com.portalcolaborador.identidade.recuperacao.*;
import static org.assertj.core.api.Assertions.*;
import static org.awaitility.Awaitility.await;

@SpringBootTest @ActiveProfiles("test") @Testcontainers @ExtendWith(OutputCaptureExtension.class)
class KafkaMaterialInseguroIT {
    static final String TOPIC=QuarentenaStore.TOPIC;
    static final Network network=Network.newNetwork();
    @Container @ServiceConnection static final PostgreSQLContainer postgres=new PostgreSQLContainer("postgres:18.7")
        .withDatabaseName("identidade_db").withUsername("identidade_user").withPassword(UUID.randomUUID().toString());
    @Container @ServiceConnection static final KafkaContainer kafka=new KafkaContainer("apache/kafka:4.2.2")
        .withNetwork(network).withNetworkAliases("kafka").withListener("kafka:29092").withEnv("KAFKA_HEAP_OPTS","-Xms256m -Xmx512m")
        .withCopyFileToContainer(MountableFile.forHostPath(java.nio.file.Path.of("../infrastructure/docker/kafka/init/01-create-topics.sh").toAbsolutePath().normalize()),"/tmp/topics.sh");
    @BeforeAll static void topics() throws Exception { assertThat(kafka.execInContainer("/bin/bash","/tmp/topics.sh").getExitCode()).isZero(); }
    @AfterAll static void network() { kafka.stop();network.close(); }
    @Autowired KafkaListenerEndpointRegistry registry;@Autowired KafkaTemplate<String,String> producer;
    @Autowired QuarentenaStore store;@Autowired JdbcTemplate jdbc;@Autowired RecuperacaoOperacional recovery;
    @Autowired ConcurrentKafkaListenerContainerFactory<String,String> factory;@Autowired CadastroListener listener;
    long send(UUID person,String raw,int partition) throws Exception { return producer.send(new ProducerRecord<>(TOPIC,partition,person.toString(),raw)).get(20,TimeUnit.SECONDS).getRecordMetadata().offset(); }
    PedidoRecuperacao pedido() { return new PedidoRecuperacao(UUID.randomUUID(),"iam:operador",PedidoRecuperacao.Motivo.ANALISE_CONCLUIDA); }
    long accounts(UUID person) { return jdbc.queryForObject("SELECT count(*) FROM contas WHERE pessoa_id=?",Long.class,person); }
    @Test void shouldPersistMetadataButNeverAcknowledgeOrPublishUnsafeMaterialAcrossFreshContainer(CapturedOutput logs) throws Exception {
        var original=registry.getListenerContainer("pessoas-cadastro");ConcurrentMessageListenerContainer<String,String> restarted=null;
        var inspector=new KafkaConsumer<String,String>(Map.of(ConsumerConfig.BOOTSTRAP_SERVERS_CONFIG,kafka.getBootstrapServers(),ConsumerConfig.ENABLE_AUTO_COMMIT_CONFIG,false,
            ConsumerConfig.KEY_DESERIALIZER_CLASS_CONFIG,StringDeserializer.class,ConsumerConfig.VALUE_DESERIALIZER_CLASS_CONFIG,StringDeserializer.class,
            ConsumerConfig.REQUEST_TIMEOUT_MS_CONFIG,5000,ConsumerConfig.DEFAULT_API_TIMEOUT_MS_CONFIG,10000));
        try {
            original.start();await().atMost(Duration.ofSeconds(25)).until(()->original.getAssignedPartitions()!=null && original.getAssignedPartitions().size()==3);
            var malformed=UUID.randomUUID();var secret=UUID.randomUUID();
            jdbc.execute("ALTER TABLE contas ADD CONSTRAINT ck_it_unsafe CHECK(email_corporativo <> 'restricted@empresa.example.com')");
            long bad=send(malformed,"{invalid private-token",0);
            var unsafe=EventosTeste.evento(UUID.randomUUID(),secret,"GERENTE","restricted@empresa.example.com","ATIVO").replace("\"data\":","\"token\":\"private-token\",\"data\":");
            long hidden=send(secret,unsafe,1);
            await().atMost(Duration.ofSeconds(25)).until(()->store.suspensao(TOPIC,0).isPresent() && store.suspensao(TOPIC,1).isPresent());
            assertThat(store.buscar(TOPIC,0,bad).orElseThrow().payload()).isNull();assertThat(store.buscar(TOPIC,1,hidden).orElseThrow().payload()).isNull();
            assertThat(store.aberta(malformed)).isTrue();assertThat(store.aberta(secret)).isTrue();
            assertThat(accounts(malformed)).isZero();assertThat(accounts(secret)).isZero();
            var dlt=List.of(new TopicPartition(PublicadorDlt.TOPIC,0),new TopicPartition(PublicadorDlt.TOPIC,1),new TopicPartition(PublicadorDlt.TOPIC,2));
            assertThat(inspector.endOffsets(dlt,Duration.ofSeconds(10)).values()).containsOnly(0L);
            jdbc.execute("ALTER TABLE contas DROP CONSTRAINT ck_it_unsafe");
            assertThat(recovery.pessoa(malformed,pedido())).isEqualTo("REJEITADA");assertThat(recovery.particao(1,pedido())).isEqualTo("REJEITADA");
            assertThat(store.suspensao(TOPIC,1)).contains(hidden);
            assertThat(jdbc.queryForObject("SELECT count(*) FROM auditoria_recuperacao WHERE resultado='REJEITADA_MATERIAL_INSEGURO'",Long.class)).isEqualTo(1);
            original.stop();restarted=factory.createContainer(TOPIC);restarted.getContainerProperties().setGroupId("identidade-service-pessoas-v1");
            restarted.setupMessageListener((MessageListener<String,String>)listener::receber);restarted.start();var running=restarted;
            await().atMost(Duration.ofSeconds(25)).until(()->running.getAssignedPartitions()!=null && running.getAssignedPartitions().size()==3);
            var behind=UUID.randomUUID();send(behind,EventosTeste.evento(UUID.randomUUID(),behind,"GERENTE","behind@empresa.example.com","ATIVO"),0);
            var healthy=UUID.randomUUID();send(healthy,EventosTeste.evento(UUID.randomUUID(),healthy,"GERENTE","healthy@empresa.example.com","ATIVO"),2);
            await().atMost(Duration.ofSeconds(25)).untilAsserted(()->assertThat(accounts(healthy)).isEqualTo(1));
            assertThat(accounts(behind)).isZero();assertThat(store.suspensao(TOPIC,0)).contains(bad);
            assertThat(logs.getAll()).doesNotContain("private-token","restricted@empresa.example.com","behind@empresa.example.com","healthy@empresa.example.com");
        } finally {
            jdbc.execute("ALTER TABLE contas DROP CONSTRAINT IF EXISTS ck_it_unsafe");
            original.stop();if(restarted!=null) { restarted.stop(); }inspector.close(org.apache.kafka.clients.consumer.CloseOptions.timeout(Duration.ofSeconds(5)));
            for(var table:List.of("auditoria_recuperacao","recuperacoes_kafka","incidentes_particao","particoes_suspensas","ocorrencias_kafka","quarentenas_pessoa","eventos_inbox","contas","restricoes_pessoa","protecoes_pessoa")) { jdbc.update("DELETE FROM "+table); }
        }
    }
}
