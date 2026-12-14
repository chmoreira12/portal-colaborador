package br.com.portalcolaborador.integration;

import java.io.File;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.sql.DriverManager;
import java.time.Duration;
import java.util.*;
import java.util.concurrent.TimeUnit;
import java.util.regex.Pattern;
import org.apache.kafka.clients.admin.*;
import org.apache.kafka.clients.consumer.*;
import org.apache.kafka.clients.producer.*;
import org.apache.kafka.common.TopicPartition;
import org.apache.kafka.common.serialization.*;
import org.junit.jupiter.api.*;
import org.testcontainers.containers.Network;
import org.testcontainers.junit.jupiter.*;
import org.testcontainers.kafka.KafkaContainer;
import org.testcontainers.postgresql.PostgreSQLContainer;
import org.testcontainers.utility.MountableFile;
import static org.assertj.core.api.Assertions.*;
import static org.awaitility.Awaitility.await;

/** Nenhuma dependência Maven de aplicação: dois processos Java e dois bancos reais. */
@Testcontainers
class ProvisionamentoDistribuidoIT {
    static final Path ROOT=Path.of("..").toAbsolutePath().normalize();
    static final String TOPIC="portal.pessoas.cadastro.v1";
    static final Network NETWORK=Network.newNetwork();
    @Container static final PostgreSQLContainer cadastro=new PostgreSQLContainer("postgres:18.7")
            .withDatabaseName("colaborador_db").withUsername("colaborador_user").withPassword(UUID.randomUUID().toString());
    @Container static final PostgreSQLContainer identidade=new PostgreSQLContainer("postgres:18.7")
            .withDatabaseName("identidade_db").withUsername("identidade_user").withPassword(UUID.randomUUID().toString());
    @Container static final KafkaContainer kafka=new KafkaContainer("apache/kafka:4.2.2")
            .withNetwork(NETWORK).withNetworkAliases("kafka").withListener("kafka:29092")
            .withEnv("KAFKA_HEAP_OPTS","-Xms256m -Xmx512m")
            .withCopyFileToContainer(MountableFile.forHostPath(ROOT.resolve("infrastructure/docker/kafka/init/01-create-topics.sh")),"/tmp/topics.sh");
    @Container static final org.testcontainers.containers.GenericContainer<?> mailpit=new org.testcontainers.containers.GenericContainer<>("axllent/mailpit:v1.34.1").withExposedPorts(1025,8025);
    static final String MAIL_KEY=java.util.Base64.getEncoder().encodeToString(java.security.SecureRandom.getSeed(32));
    private String activationToken;
    private final String activationPassword="frase de teste "+UUID.randomUUID();
    @BeforeAll static void provisionTopics() throws Exception { assertThat(kafka.execInContainer("/bin/bash","/tmp/topics.sh").getExitCode()).isZero(); }
    @AfterAll static void releaseNetwork() { kafka.stop();NETWORK.close(); }
    private static String java() { return Path.of(System.getProperty("java.home"),"bin","java").toString(); }
    private Process start(List<String> command,PostgreSQLContainer db,Path log) throws Exception {
        // Filhos não herdam o ambiente do runner: limitar cada JVM explicitamente,
        // inclusive temporários em disco quando configurados pelo executor de testes.
        var boundedCommand=new ArrayList<>(command);
        boundedCommand.addAll(1,List.of("-Xmx256m","-XX:MaxMetaspaceSize=192m","-XX:ActiveProcessorCount=2",
                "-Djava.io.tmpdir="+System.getProperty("java.io.tmpdir")));
        var builder=new ProcessBuilder(boundedCommand).directory(ROOT.toFile()).redirectErrorStream(true).redirectOutput(log.toFile());
        var env=builder.environment();env.clear();env.put("LANG","C.UTF-8");env.put("TZ","UTC");env.put("SPRING_DATASOURCE_URL",db.getJdbcUrl());env.put("SPRING_DATASOURCE_USERNAME",db.getUsername());
        env.put("SPRING_DATASOURCE_PASSWORD",db.getPassword());env.put("KAFKA_BOOTSTRAP_SERVERS",kafka.getBootstrapServers());
        env.put("SMTP_HOST",mailpit.getHost());env.put("SMTP_PORT",mailpit.getMappedPort(1025).toString());
        env.put("SPRING_MAIL_HOST",mailpit.getHost());env.put("SPRING_MAIL_PORT",mailpit.getMappedPort(1025).toString());
        env.put("SMTP_AUTH","false");env.put("SMTP_STARTTLS","false");env.put("SMTP_STARTTLS_REQUIRED","false");
        env.put("PORTAL_CONVITES_CHAVE",MAIL_KEY);env.put("PORTAL_CONVITES_VERSAOCHAVE","e2e");
        env.put("PORTAL_CONVITES_ORIGEM","http://127.0.0.1:4200");env.put("PORTAL_CONVITES_REMETENTE","portal@example.com");env.put("PORTAL_CONVITES_LOCAL","true");
        if(activationToken!=null) {env.put("PORTAL_TEST_TOKEN",activationToken);env.put("PORTAL_TEST_PASSWORD",activationPassword);}
        env.put("SERVER_ADDRESS","127.0.0.1");env.put("SERVER_PORT","0");env.put("SPRING_PROFILES_ACTIVE","dev");
        return builder.start();
    }
    private long count(String table) throws Exception {
        String query=switch(table) { case "contas" -> "SELECT count(*) FROM contas";case "eventos_inbox" -> "SELECT count(*) FROM eventos_inbox";default -> throw new IllegalArgumentException("Tabela de teste inválida."); };
        try(var c=DriverManager.getConnection(identidade.getJdbcUrl(),identidade.getUsername(),identidade.getPassword());
                var s=c.createStatement();var rs=s.executeQuery(query)) { rs.next();return rs.getLong(1); }
    }
    private void stop(Process process) throws Exception {
        if(process==null) { return; }process.destroy();if(!process.waitFor(15,TimeUnit.SECONDS)) { process.destroyForcibly();assertThat(process.waitFor(10,TimeUnit.SECONDS)).isTrue(); }
    }
    @Test void shouldRegisterPublishProvisionAndReplayAcrossIndependentApplications() throws Exception {
        var temp=Files.createTempDirectory("portal-cross-service-");var identityLog=temp.resolve("identity.log");var producerLog=temp.resolve("producer.log");
        Process identityProcess=null,producerProcess=null,activationProcess=null;boolean smtpPaused=false;
        var activationLog=temp.resolve("activation.log");
        try {
            var identityJar=ROOT.resolve("identidade-service/target/identidade-service-0.0.1-SNAPSHOT.jar");assertThat(identityJar).exists();
            mailpit.getDockerClient().pauseContainerCmd(mailpit.getContainerId()).exec();smtpPaused=true;
            identityProcess=start(List.of(java(),"-jar",identityJar.toString()),identidade,identityLog);
            var runningIdentity=identityProcess;
            await().atMost(Duration.ofSeconds(75)).untilAsserted(()->{
                assertThat(runningIdentity.isAlive()).as("processo identidade deve permanecer ativo").isTrue();
                assertThat(Files.readString(identityLog)).contains("Started IdentidadeServiceApplication");
            });
            // Copiar somente o launcher, nunca expor outras fixtures/slices no component scan do processo.
            var fixtureName="br/com/portalcolaborador/colaborador/integration/CadastroPublicacaoFixture.class";
            var fixtureDir=temp.resolve("fixture");var fixtureClass=fixtureDir.resolve(fixtureName);Files.createDirectories(fixtureClass.getParent());
            Files.copy(ROOT.resolve("colaborador-service/target/test-classes").resolve(fixtureName),fixtureClass);
            var dependencyCp=Files.readString(ROOT.resolve("colaborador-service/target/integration-classpath.txt")).trim();
            var cp=ROOT.resolve("colaborador-service/target/classes")+File.pathSeparator+fixtureDir+File.pathSeparator+dependencyCp;
            producerProcess=start(List.of(java(),"-cp",cp,"br.com.portalcolaborador.colaborador.integration.CadastroPublicacaoFixture"),cadastro,producerLog);
            assertThat(producerProcess.waitFor(90,TimeUnit.SECONDS)).as("launcher cadastral deve encerrar").isTrue();
            assertThat(producerProcess.exitValue()).as("cadastro e publicação reais devem concluir").isZero();
            var text=Files.readString(producerLog);var matcher=Pattern.compile("FIXTURE_PESSOA=([0-9a-f-]{36})").matcher(text);assertThat(matcher.find()).isTrue();
            var pessoa=UUID.fromString(matcher.group(1));
            await().atMost(Duration.ofSeconds(40)).untilAsserted(()->{assertThat(count("contas")).isEqualTo(1);assertThat(count("eventos_inbox")).isEqualTo(1);});
            try(var c=DriverManager.getConnection(identidade.getJdbcUrl(),identidade.getUsername(),identidade.getPassword());
                    var statement=c.prepareStatement("SELECT papel,situacao_cadastral,estado_ativacao,email_corporativo FROM contas WHERE pessoa_id=?")) {
                statement.setObject(1,pessoa);try(var rs=statement.executeQuery()) { assertThat(rs.next()).isTrue();assertThat(rs.getString(1)).isEqualTo("GERENTE");
                    assertThat(rs.getString(2)).isEqualTo("ATIVO");assertThat(rs.getString(3)).isEqualTo("PENDENTE_ATIVACAO");assertThat(rs.getString(4)).isEqualTo("cross@empresa.example.com"); }
            }
            // Reinício real preserva fila cifrada e convite; nada foi aceito pelo SMTP pausado.
            await().atMost(Duration.ofSeconds(35)).untilAsserted(()->{
                try(var c=DriverManager.getConnection(identidade.getJdbcUrl(),identidade.getUsername(),identidade.getPassword());var query=c.prepareStatement("SELECT count(*) FROM notificacoes_convite WHERE estado='PENDENTE' AND tentativas>=1 AND cifra IS NOT NULL");var rs=query.executeQuery()) {rs.next();assertThat(rs.getLong(1)).isEqualTo(1);}
            });
            stop(identityProcess);mailpit.getDockerClient().unpauseContainerCmd(mailpit.getContainerId()).exec();smtpPaused=false;
            identityProcess=start(List.of(java(),"-jar",identityJar.toString()),identidade,identityLog);
            await().atMost(Duration.ofSeconds(75)).untilAsserted(()->{
                try(var c=DriverManager.getConnection(identidade.getJdbcUrl(),identidade.getUsername(),identidade.getPassword());var query=c.prepareStatement("SELECT count(*) FROM notificacoes_convite WHERE estado='ENVIADO' AND cifra IS NULL AND nonce IS NULL");var rs=query.executeQuery()) {rs.next();assertThat(rs.getLong(1)).isEqualTo(1);}
            });
            try(var http=java.net.http.HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(3)).build()) {
                String base="http://"+mailpit.getHost()+":"+mailpit.getMappedPort(8025)+"/api/v1/";
                var listing=http.send(java.net.http.HttpRequest.newBuilder(java.net.URI.create(base+"messages")).timeout(Duration.ofSeconds(5)).build(),java.net.http.HttpResponse.BodyHandlers.ofString());
                assertThat(listing.statusCode()).isEqualTo(200);var json=new tools.jackson.databind.json.JsonMapper();var messages=json.readTree(listing.body()).path("messages");assertThat(messages.size()).isEqualTo(1);
                assertThat(messages.get(0).path("To").get(0).path("Address").asString().equals("cross@empresa.example.com")).isTrue();
                String id=messages.get(0).path("ID").asString();
                var body=http.send(java.net.http.HttpRequest.newBuilder(java.net.URI.create(base+"message/"+id)).timeout(Duration.ofSeconds(5)).build(),java.net.http.HttpResponse.BodyHandlers.ofString());
                assertThat(body.statusCode()).isEqualTo(200);String content=json.readTree(body.body()).path("Text").asString();assertThat(content.contains("24 horas")).isTrue();
                var match=Pattern.compile("http://127\\.0\\.0\\.1:4200/ativacao#token=([A-Za-z0-9_-]{43})").matcher(content);assertThat(match.find()).isTrue();activationToken=match.group(1);
            }
            var activationName="br/com/portalcolaborador/identidade/integration/AtivacaoFixture.class";
            var activationDir=temp.resolve("activation-fixture");var activationClass=activationDir.resolve(activationName);Files.createDirectories(activationClass.getParent());
            Files.copy(ROOT.resolve("identidade-service/target/test-classes").resolve(activationName),activationClass);
            activationProcess=start(List.of(java(),"-Dloader.main=br.com.portalcolaborador.identidade.integration.AtivacaoFixture","-Dloader.path="+activationDir.toUri(),"-cp",identityJar.toString(),"org.springframework.boot.loader.launch.PropertiesLauncher"),identidade,activationLog);
            assertThat(activationProcess.waitFor(75,TimeUnit.SECONDS)).isTrue();assertThat(activationProcess.exitValue()).isZero();
            assertThat(Files.readString(activationLog)).contains("ATIVACAO_TESTE_CONCLUIDA");
            try(var c=DriverManager.getConnection(identidade.getJdbcUrl(),identidade.getUsername(),identidade.getPassword());var query=c.prepareStatement("SELECT estado_ativacao,(SELECT count(*) FROM credenciais cr WHERE cr.conta_id=c.id),(SELECT count(*) FROM tokens_ativacao t WHERE t.conta_id=c.id AND estado='CONSUMIDO') FROM contas c WHERE pessoa_id=?")) {
                query.setObject(1,pessoa);try(var rs=query.executeQuery()) {assertThat(rs.next()).isTrue();assertThat(rs.getString(1)).isEqualTo("ATIVA");assertThat(rs.getInt(2)).isEqualTo(1);assertThat(rs.getInt(3)).isEqualTo(1);}
            }
            ConsumerRecord<String,String> original=null;
            var consumer=new KafkaConsumer<String,String>(Map.of(ConsumerConfig.BOOTSTRAP_SERVERS_CONFIG,kafka.getBootstrapServers(),
                    ConsumerConfig.GROUP_ID_CONFIG,"cross-inspection-"+UUID.randomUUID(),ConsumerConfig.AUTO_OFFSET_RESET_CONFIG,"earliest",
                    ConsumerConfig.ENABLE_AUTO_COMMIT_CONFIG,false,ConsumerConfig.KEY_DESERIALIZER_CLASS_CONFIG,StringDeserializer.class,
                    ConsumerConfig.VALUE_DESERIALIZER_CLASS_CONFIG,StringDeserializer.class));
            try {
                consumer.subscribe(List.of(TOPIC));long deadline=System.nanoTime()+Duration.ofSeconds(25).toNanos();
                while(original==null && System.nanoTime()<deadline) {
                    for(var record:consumer.poll(Duration.ofMillis(500))) { if(pessoa.toString().equals(record.key())) { original=record;break; } }
                }
            } finally { consumer.close(org.apache.kafka.clients.consumer.CloseOptions.timeout(Duration.ofSeconds(5))); }
            assertThat(original).isNotNull();assertThat(original.key()).isEqualTo(pessoa.toString());
            RecordMetadata resent;
            var producer=new KafkaProducer<String,String>(Map.of(ProducerConfig.BOOTSTRAP_SERVERS_CONFIG,kafka.getBootstrapServers(),
                    ProducerConfig.KEY_SERIALIZER_CLASS_CONFIG,StringSerializer.class,ProducerConfig.VALUE_SERIALIZER_CLASS_CONFIG,StringSerializer.class,
                    ProducerConfig.ACKS_CONFIG,"all",ProducerConfig.ENABLE_IDEMPOTENCE_CONFIG,true,ProducerConfig.MAX_BLOCK_MS_CONFIG,5000L,
                    ProducerConfig.REQUEST_TIMEOUT_MS_CONFIG,5000,ProducerConfig.DELIVERY_TIMEOUT_MS_CONFIG,10000));
            try { resent=producer.send(new ProducerRecord<>(TOPIC,original.key(),original.value())).get(15,TimeUnit.SECONDS); }
            finally { producer.close(Duration.ofSeconds(5)); }
            var admin=AdminClient.create(Map.of(AdminClientConfig.BOOTSTRAP_SERVERS_CONFIG,kafka.getBootstrapServers(),
                AdminClientConfig.REQUEST_TIMEOUT_MS_CONFIG,5000,AdminClientConfig.DEFAULT_API_TIMEOUT_MS_CONFIG,10000));
            try {
                await().atMost(Duration.ofSeconds(30)).untilAsserted(()->{
                    var offsets=admin.listConsumerGroupOffsets("identidade-service-pessoas-v1").partitionsToOffsetAndMetadata().get(10,TimeUnit.SECONDS);
                    assertThat(offsets.get(new TopicPartition(TOPIC,resent.partition()))).isNotNull();
                    assertThat(offsets.get(new TopicPartition(TOPIC,resent.partition())).offset()).isGreaterThan(resent.offset());
                });
            } finally { admin.close(Duration.ofSeconds(5)); }
            assertThat(count("contas")).isEqualTo(1);assertThat(count("eventos_inbox")).isEqualTo(1);
            assertThat(cadastro.getDatabaseName()).isNotEqualTo(identidade.getDatabaseName());assertThat(cadastro.getUsername()).isNotEqualTo(identidade.getUsername());
            assertThatThrownBy(()->{try(var forbidden=DriverManager.getConnection(identidade.getJdbcUrl(),cadastro.getUsername(),cadastro.getPassword())) {
                assertThat(forbidden.isValid(1)).isTrue();
            }}).isInstanceOf(java.sql.SQLException.class);
            for(var log:List.of(identityLog,producerLog,activationLog)) { assertThat(Files.readString(log).contains(MAIL_KEY)).isFalse(); assertThat(Files.readString(log).contains(activationToken)).isFalse();assertThat(Files.readString(log).contains(activationPassword)).isFalse(); assertThat(Files.readString(log)).doesNotContain("cross@empresa.example.com","52998224725","CROSS_001",cadastro.getPassword(),identidade.getPassword()); }
        } finally {
            if(smtpPaused) {mailpit.getDockerClient().unpauseContainerCmd(mailpit.getContainerId()).exec();}
            stop(activationProcess);
            try {
                stop(producerProcess);
            } finally {
                try {
                    stop(identityProcess);
                } finally {
                    try(var paths=Files.walk(temp)) {
                        for(var path:paths.sorted(Comparator.reverseOrder()).toList()) { Files.deleteIfExists(path); }
                    }
                }
            }
        }
    }
}
