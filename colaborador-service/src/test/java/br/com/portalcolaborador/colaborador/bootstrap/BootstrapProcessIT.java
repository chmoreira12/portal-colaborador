package br.com.portalcolaborador.colaborador.bootstrap;

import java.nio.file.*;
import java.nio.file.attribute.PosixFilePermissions;
import java.time.Duration;
import java.util.*;
import java.util.concurrent.TimeUnit;
import org.junit.jupiter.api.*;
import org.junit.jupiter.api.io.TempDir;
import org.testcontainers.junit.jupiter.*;
import org.testcontainers.postgresql.PostgreSQLContainer;
import static org.assertj.core.api.Assertions.*;

@Testcontainers
class BootstrapProcessIT {
    @Container static final PostgreSQLContainer postgres = new PostgreSQLContainer("postgres:18.7")
        .withDatabaseName("bootstrap_process").withUsername("teste").withPassword(UUID.randomUUID().toString());
    @TempDir Path temp;
    private Path config, key;
    @BeforeEach void preparar() throws Exception {
        config = temp.resolve("entrada.json"); key = temp.resolve("chave");
        Files.writeString(config, """
            {"operacaoId":"%s","responsavel":"operador:teste","nome":"Gerente Sintético","cpf":"52998224725",
             "emailCorporativo":"bootstrap@empresa.example.com","matricula":"BOOT_PROC","cargo":"Gerente","dataAdmissao":"2026-01-15"}
            """.formatted(UUID.randomUUID()));
        Files.writeString(key, Base64.getEncoder().encodeToString(java.security.SecureRandom.getSeed(32)));
        for (var p : List.of(config,key)) { Files.setPosixFilePermissions(p,PosixFilePermissions.fromString("r--------")); }
    }
    private int executar(String profiles, String web, Path input) throws Exception {
        Path log = temp.resolve(UUID.randomUUID()+".log");
        var command = new ArrayList<>(List.of(Path.of(System.getProperty("java.home"),"bin","java").toString(),
            "-Xmx256m","-XX:MaxMetaspaceSize=192m","-XX:ActiveProcessorCount=2","-jar","target/colaborador-service-0.0.1-SNAPSHOT.jar"));
        var builder = new ProcessBuilder(command).redirectErrorStream(true).redirectOutput(log.toFile());
        var env=builder.environment();
        env.put("SPRING_PROFILES_ACTIVE",profiles); env.put("SPRING_MAIN_WEB_APPLICATION_TYPE",web);
        env.put("SPRING_DATASOURCE_URL",postgres.getJdbcUrl()); env.put("SPRING_DATASOURCE_USERNAME",postgres.getUsername());env.put("SPRING_DATASOURCE_PASSWORD",postgres.getPassword());
        env.put("SPRING_FLYWAY_ENABLED","true");env.put("KAFKA_BOOTSTRAP_SERVERS","127.0.0.1:1");
        env.put("BOOTSTRAP_CONFIG_FILE",input.toAbsolutePath().toString());env.put("BOOTSTRAP_KEY_FILE",key.toAbsolutePath().toString());env.put("BOOTSTRAP_KEY_VERSION","teste-v1");
        env.put("SPRING_APPLICATION_JSON","{\"portal\":{\"pessoas\":{\"dominios-permitidos\":[\"empresa.example.com\"]}}}");
        var process=builder.start();
        try {
            assertThat(process.waitFor(Duration.ofSeconds(70).toMillis(),TimeUnit.MILLISECONDS)).isTrue();
            var output=Files.readString(log);
            for(var secret:List.of("52998224725","bootstrap@empresa.example.com","Gerente Sintético")) { assertThat(output.contains(secret)).isFalse(); }
            assertThat(output.contains("Tomcat started")).isFalse();
            return process.exitValue();
        } finally { if(process.isAlive()){process.destroy();if(!process.waitFor(10,TimeUnit.SECONDS)){process.destroyForcibly();process.waitFor(10,TimeUnit.SECONDS);}} }
    }
    @Test void shouldRunOnceReplayAndRejectDivergenceWithoutWebOrKafkaWorker() throws Exception {
        assertThat(executar("bootstrap","none",config)).isZero();
        assertThat(executar("bootstrap","none",config)).isZero();
        try(var connection=java.sql.DriverManager.getConnection(postgres.getJdbcUrl(),postgres.getUsername(),postgres.getPassword());var statement=connection.createStatement()) {
            try(var rows=statement.executeQuery("SELECT (SELECT count(*) FROM pessoas)=1 AND (SELECT count(*) FROM eventos_outbox WHERE estado='PENDENTE')=1 AND (SELECT estado='INICIALIZADO' FROM controle_bootstrap)")){assertThat(rows.next()).isTrue();assertThat(rows.getBoolean(1)).isTrue();}
        }
        var divergent=temp.resolve("divergente.json");Files.writeString(divergent,Files.readString(config).replace("BOOT_PROC","BOOT_OTHER"));Files.setPosixFilePermissions(divergent,PosixFilePermissions.fromString("r--------"));
        assertThat(executar("bootstrap","none",divergent)).isEqualTo(2);
        assertThat(executar("bootstrap,dev","none",config)).isNotZero();
        assertThat(executar("bootstrap","servlet",config)).isNotZero();
        assertThat(executar("bootstrap","none",temp.resolve("ausente"))).isEqualTo(2);
    }
}
