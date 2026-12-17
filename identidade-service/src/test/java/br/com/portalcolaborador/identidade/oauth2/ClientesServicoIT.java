package br.com.portalcolaborador.identidade.oauth2;

import java.time.*;
import java.util.*;
import org.junit.jupiter.api.*;
import org.junit.jupiter.api.extension.ExtendWith;
import org.flywaydb.core.Flyway;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.system.*;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.ApplicationContext;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.datasource.SingleConnectionDataSource;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.oauth2.core.*;
import org.springframework.security.oauth2.server.authorization.client.*;
import org.springframework.security.oauth2.server.authorization.settings.*;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.testcontainers.junit.jupiter.*;
import org.testcontainers.postgresql.PostgreSQLContainer;
import static org.assertj.core.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest @ActiveProfiles("test") @AutoConfigureMockMvc @Testcontainers
@ExtendWith(OutputCaptureExtension.class) @TestMethodOrder(MethodOrderer.OrderAnnotation.class)
class ClientesServicoIT {
    @Container @ServiceConnection static final PostgreSQLContainer postgres=new PostgreSQLContainer("postgres:18.7")
        .withDatabaseName("clientes_oauth").withUsername("teste").withPassword(UUID.randomUUID().toString());
    @Autowired ClientesServico repo;@Autowired JdbcTemplate jdbc;@Autowired PasswordEncoder encoder;
    @Autowired MockMvc mvc;@Autowired ApplicationContext context;@Autowired Flyway flyway;
    private String secret,hash;private final List<String> protegidos=new ArrayList<>();
    @BeforeEach void preparar() {secret=Base64.getUrlEncoder().withoutPadding().encodeToString(java.security.SecureRandom.getSeed(32));hash=encoder.encode(secret);protegidos.add(secret);protegidos.add(hash);}
    @AfterEach void limpar(CapturedOutput output) {
        try {for(var value:protegidos){assertThat(output.getAll().contains(value)).isFalse();}}
        finally {jdbc.update("DELETE FROM oauth2_registered_client");}
    }
    private RegisteredClient novo(String clientId) {
        return RegisteredClient.withId(UUID.randomUUID().toString()).clientId(clientId).clientName("Aplicação sintética")
            .clientIdIssuedAt(Instant.now().truncatedTo(java.time.temporal.ChronoUnit.SECONDS)).clientSecret(hash)
            .clientAuthenticationMethod(ClientAuthenticationMethod.CLIENT_SECRET_BASIC)
            .authorizationGrantType(AuthorizationGrantType.CLIENT_CREDENTIALS).scope("sessoes:validar")
            .tokenSettings(TokenSettings.builder().accessTokenTimeToLive(Duration.ofMinutes(5)).build()).build();
    }
    @Test @Order(1) void shouldApplyV14WithoutCreatingClientsSessionsOrPrematureEndpoints() throws Exception {
        assertThat(flyway.info().current().getVersion().getVersion()).isEqualTo("15");
        for(var table:List.of("oauth2_registered_client","contas","sessoes")) {assertThat(jdbc.queryForObject("SELECT count(*) FROM "+table,Long.class)).isZero();}
        assertThat(context.getBeansOfType(RegisteredClientRepository.class)).containsOnlyKeys("clientesServico");
        assertThat(context.getBeansOfType(SecurityFilterChain.class)).containsKey("servidorOAuth");
        for(var path:List.of("/oauth2/token","/.well-known/oauth-authorization-server","/.well-known/openid-configuration","/login")) {
            mvc.perform(get(path)).andExpect(status().isUnauthorized());
        }
        mvc.perform(get("/oauth2/jwks")).andExpect(status().isOk());
        mvc.perform(post("/oauth2/token").header("X-Portal-Service-Request","1").param("grant_type","client_credentials")).andExpect(status().isUnauthorized());
        mvc.perform(get("/actuator/health")).andExpect(status().isOk());
    }
    @Test void shouldPersistOfficialSettingsHashAndScopesWithExplicitEnablement() {
        var client=RegisteredClient.from(novo("cliente-a")).scope("identidade:sincronizar").build();repo.save(client);
        assertThat(repo.findById(client.getId())).isNull();assertThat(repo.findByClientId(client.getClientId())).isNull();
        String stored=jdbc.queryForObject("SELECT client_secret FROM oauth2_registered_client",String.class);
        assertThat(stored.equals(hash)).isTrue();assertThat(stored.contains(secret)).isFalse();assertThat(stored.startsWith("{bcrypt}$2a$12$")).isTrue();
        assertThat(encoder.matches(secret,stored)).isTrue();
        repo.definirHabilitado(UUID.fromString(client.getId()),true);
        var found=repo.findByClientId(client.getClientId());assertThat(found.getId()).isEqualTo(client.getId());
        assertThat(repo.findById(client.getId()).getScopes()).containsExactlyInAnyOrder("sessoes:validar","identidade:sincronizar");
        assertThat(found.getTokenSettings().getAccessTokenTimeToLive()).isEqualTo(Duration.ofMinutes(5));
        assertThat(found.getTokenSettings().getSettings()).isEqualTo(client.getTokenSettings().getSettings());
        assertThat(found.getClientSettings().getSettings()).containsAllEntriesOf(client.getClientSettings().getSettings()).containsKey(ClientesServico.REVISAO);
        assertThat(found.getAuthorizationGrantTypes()).containsExactly(AuthorizationGrantType.CLIENT_CREDENTIALS);
        assertThat(found.toString().contains(hash)).isFalse();
    }
    @Test void shouldEnforceGlobalClientIdUniquenessInPostgres() {
        var first=novo("cliente-a");var other=UUID.randomUUID().toString();var otherHash=encoder.encode(other);protegidos.add(other);protegidos.add(otherHash);
        var second=RegisteredClient.from(novo("cliente-b")).clientSecret(otherHash).build();repo.save(first);repo.save(second);
        assertThatThrownBy(()->jdbc.update("UPDATE oauth2_registered_client SET client_id=? WHERE id=?",first.getClientId(),second.getId()))
            .isInstanceOf(org.springframework.dao.DataIntegrityViolationException.class);
        assertThat(jdbc.queryForObject("SELECT count(*) FROM oauth2_registered_client",Long.class)).isEqualTo(2);
    }
    @Test void shouldBlockDurablyAndPreserveBlockingDuringCredentialRotation() throws Exception {
        var client=novo("cliente-a");repo.save(client);repo.definirHabilitado(UUID.fromString(client.getId()),true);
        repo.definirHabilitado(UUID.fromString(client.getId()),false);
        var next=UUID.randomUUID().toString();var nextHash=encoder.encode(next);protegidos.add(next);protegidos.add(nextHash);
        repo.save(RegisteredClient.from(client).clientSecret(nextHash).clientSecretExpiresAt(Instant.now().plus(Duration.ofDays(30))).build());
        try(var independent=new SingleConnectionDataSource(java.sql.DriverManager.getConnection(postgres.getJdbcUrl(),postgres.getUsername(),postgres.getPassword()),true)) {
            var restarted=new ClientesServico(new JdbcTemplate(independent));assertThat(restarted.findByClientId(client.getClientId())).isNull();
            repo.definirHabilitado(UUID.fromString(client.getId()),true);
            var persisted=restarted.findById(client.getId());assertThat(persisted.getClientSecret().equals(nextHash)).isTrue();
            assertThat(persisted.getClientSecretExpiresAt()).isNotNull();
        }
        assertThat(repo.findById(UUID.randomUUID().toString())).isNull();
        assertThat(repo.findByClientId("inexistente")).isNull();
        assertThat(jdbc.queryForObject("SELECT count(*) FROM sessoes",Long.class)).isZero();
    }
    @Test void shouldRejectUnsafeStorageAndGrantChangesEvenThroughDirectSql() {
        var client=novo("cliente-a");repo.save(client);
        for(var change:Map.of("client_secret","texto-nao-codificado","authorization_grant_types","password","client_authentication_methods","none","scopes","*" ).entrySet()) {
            // Identificadores sintéticos de coluna fixos no próprio teste; nenhum dado externo.
            assertThatThrownBy(()->jdbc.update("UPDATE oauth2_registered_client SET "+change.getKey()+"=? WHERE id=?",change.getValue(),client.getId()))
                .isInstanceOf(org.springframework.dao.DataIntegrityViolationException.class);
        }
        assertThat(jdbc.queryForObject("SELECT client_secret FROM oauth2_registered_client",String.class).equals(hash)).isTrue();
    }
    @Test void shouldUpgradeV13WithoutChangingExistingIdentityData() throws Exception {
        var database="oauth_upgrade_"+UUID.randomUUID().toString().replace("-","");jdbc.execute("CREATE DATABASE "+database);
        String url=postgres.getJdbcUrl().replace("/"+postgres.getDatabaseName(),"/"+database);
        var person=UUID.randomUUID();var account=UUID.randomUUID();
        try {
            Flyway.configure().dataSource(url,postgres.getUsername(),postgres.getPassword()).target("13").load().migrate();
            try(var connection=java.sql.DriverManager.getConnection(url,postgres.getUsername(),postgres.getPassword());var statement=connection.prepareStatement("INSERT INTO protecoes_pessoa(pessoa_id) VALUES (?)")) {
                statement.setObject(1,person);statement.executeUpdate();
                try(var insert=connection.prepareStatement("INSERT INTO contas(id,pessoa_id,email_corporativo,papel,situacao_cadastral,estado_ativacao,versao_observada,versao,criado_em,alterado_em) VALUES (?,?,'migracao@empresa.example.com','GERENTE','ATIVO','PENDENTE_ATIVACAO',1,0,now(),now())")) {insert.setObject(1,account);insert.setObject(2,person);insert.executeUpdate();}
            }
            var migrated=Flyway.configure().dataSource(url,postgres.getUsername(),postgres.getPassword()).target("14").load();migrated.migrate();
            assertThat(migrated.info().current().getVersion().getVersion()).isEqualTo("14");
            try(var connection=java.sql.DriverManager.getConnection(url,postgres.getUsername(),postgres.getPassword());var statement=connection.createStatement();var rows=statement.executeQuery("SELECT id,pessoa_id FROM contas")) {
                assertThat(rows.next()).isTrue();assertThat(rows.getObject(1)).isEqualTo(account);assertThat(rows.getObject(2)).isEqualTo(person);
            }
        } finally {jdbc.execute("DROP DATABASE "+database+" WITH (FORCE)");}
    }
}
