package br.com.portalcolaborador.identidade.oauth2;

import java.time.*;
import java.util.*;
import org.junit.jupiter.api.*;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.system.*;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.ApplicationContext;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.crypto.password.*;
import org.springframework.security.oauth2.core.*;
import org.springframework.security.oauth2.server.authorization.*;
import org.springframework.security.oauth2.server.authorization.client.RegisteredClient;
import org.springframework.security.oauth2.server.authorization.settings.AuthorizationServerSettings;
import org.springframework.security.oauth2.server.authorization.token.OAuth2TokenGenerator;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.testcontainers.junit.jupiter.*;
import org.testcontainers.postgresql.PostgreSQLContainer;
import static org.assertj.core.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest @ActiveProfiles("test") @AutoConfigureMockMvc @Testcontainers @ExtendWith(OutputCaptureExtension.class)
class AutenticacaoClientesIT {
    @Container @ServiceConnection static final PostgreSQLContainer postgres=new PostgreSQLContainer("postgres:18.7")
        .withDatabaseName("autenticacao_clientes").withUsername("teste").withPassword(UUID.randomUUID().toString());
    @Autowired AutenticacaoClientes auth;@Autowired ClientesServico repo;@Autowired PasswordEncoder encoder;
    @Autowired JdbcTemplate jdbc;@Autowired ApplicationContext context;@Autowired MockMvc mvc;
    @Autowired AuthorizationServerSettings settings;
    private String secret,hash;private RegisteredClient client;
    @BeforeEach void preparar() {
        secret=" Segredo sintético com espaços "+UUID.randomUUID();hash=encoder.encode(secret);
        client=RegisteredClient.withId(UUID.randomUUID().toString()).clientId("cliente-teste").clientName("Aplicação de teste")
            .clientIdIssuedAt(Instant.now().minusSeconds(60)).clientSecret(hash)
            .clientAuthenticationMethod(ClientAuthenticationMethod.CLIENT_SECRET_BASIC).authorizationGrantType(AuthorizationGrantType.CLIENT_CREDENTIALS)
            .scope("sessoes:validar").scope("identidade:sincronizar").build();
        repo.save(client);repo.definirHabilitado(UUID.fromString(client.getId()),true);
    }
    @AfterEach void limpar(CapturedOutput output) {
        try {assertThat(output.getAll().contains(secret)).isFalse();assertThat(output.getAll().contains(hash)).isFalse();}
        finally {jdbc.update("DELETE FROM oauth2_registered_client");}
    }
    private IdentidadeCliente autenticar(String id,String value,ClientAuthenticationMethod method,String grant,Set<String> scopes) {
        return auth.autenticar(id,value.toCharArray(),method,grant,scopes);
    }
    private IdentidadeCliente valido() {return autenticar(client.getClientId(),secret,ClientAuthenticationMethod.CLIENT_SECRET_BASIC,"client_credentials",Set.of("sessoes:validar"));}
    private void rejeitar(Runnable call,String code) {
        try {call.run();fail("Era esperada rejeição OAuth2");}
        catch(OAuth2AuthenticationException failure) {
            assertThat(failure.getError().getErrorCode()).isEqualTo(code);assertThat(failure.getError().getDescription()).isEqualTo("AUTENTICACAO_CLIENTE_REJEITADA");assertThat(failure.getCause()).isNull();
            assertThat(failure.getMessage().contains(secret)).isFalse();assertThat(failure.getMessage().contains(hash)).isFalse();
        }
    }
    @Test void shouldAuthenticateUsingRealBcryptAndReturnOnlyAuthorizedClientIdentity() {
        var identity=valido();assertThat(identity.id()).isEqualTo(UUID.fromString(client.getId()));assertThat(identity.clientId()).isEqualTo(client.getClientId());
        assertThat(identity.scopes()).containsExactly("sessoes:validar");assertThat(identity.toString()).isEqualTo("CLIENTE_AUTENTICADO");
        assertThat(autenticar(client.getClientId(),secret,ClientAuthenticationMethod.CLIENT_SECRET_BASIC,"client_credentials",Set.of()).scopes()).containsExactlyInAnyOrderElementsOf(client.getScopes());
        assertThat(org.springframework.security.core.context.SecurityContextHolder.getContext().getAuthentication()).isNull();
    }
    @Test void shouldRejectWrongSecretUnknownAndBlockedClientWithoutLeakingDetails() {
        rejeitar(()->autenticar(client.getClientId(),"incorreto",ClientAuthenticationMethod.CLIENT_SECRET_BASIC,"client_credentials",Set.of()),"invalid_client");
        rejeitar(()->autenticar("cliente-inexistente",secret,ClientAuthenticationMethod.CLIENT_SECRET_BASIC,"client_credentials",Set.of()),"invalid_client");
        repo.definirHabilitado(UUID.fromString(client.getId()),false);rejeitar(this::valido,"invalid_client");
    }
    @Test void shouldRejectUnauthorizedMethodsAndGrantsWithoutEnablingAlternativeFlows() {
        for(var method:List.of(ClientAuthenticationMethod.CLIENT_SECRET_POST,ClientAuthenticationMethod.NONE,ClientAuthenticationMethod.PRIVATE_KEY_JWT)) {
            rejeitar(()->autenticar(client.getClientId(),secret,method,"client_credentials",Set.of()),"invalid_client");
        }
        for(var grant:List.of("password","authorization_code","refresh_token")) {
            rejeitar(()->autenticar(client.getClientId(),secret,ClientAuthenticationMethod.CLIENT_SECRET_BASIC,grant,Set.of()),"unsupported_grant_type");
        }
    }
    @Test void shouldEnforceRegisteredScopesUsingOfficialValidator() {
        for(String scope:List.of("*","reautenticacoes:consumir","scope:inexistente")) {
            rejeitar(()->autenticar(client.getClientId(),secret,ClientAuthenticationMethod.CLIENT_SECRET_BASIC,"client_credentials",Set.of(scope)),"invalid_scope");
        }
    }
    @Test void shouldHonorSecretExpiryAndPreserveSupportedCostWithoutAutomaticCredentialMutation() {
        repo.save(RegisteredClient.from(client).clientSecretExpiresAt(Instant.now().minusSeconds(1)).build());rejeitar(this::valido,"invalid_client");
        var low=new org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder(10);var previous="{bcrypt}"+low.encode(secret);
        repo.save(RegisteredClient.from(client).clientSecret(previous).build());assertThat(valido().id()).isEqualTo(UUID.fromString(client.getId()));
        assertThat(jdbc.queryForObject("SELECT client_secret FROM oauth2_registered_client",String.class).equals(previous)).isTrue();
    }
    @Test void shouldFailClosedOnRealPersistenceOutageWithSanitizedServerError() {
        jdbc.execute("ALTER TABLE oauth2_registered_client RENAME TO clientes_indisponiveis");
        try {rejeitar(this::valido,"server_error");}
        finally {jdbc.execute("ALTER TABLE clientes_indisponiveis RENAME TO oauth2_registered_client");}
        assertThat(valido().id()).isEqualTo(UUID.fromString(client.getId()));
    }
    @Test void shouldKeepAllHttpFlowsAndTokenGenerationUnavailableEvenWithValidClient() throws Exception {
        assertThat(settings.getIssuer()).isEqualTo("https://identity.example.com");
        assertThat(context.getBeansOfType(SecurityFilterChain.class)).containsKey("servidorOAuth");
        assertThat(context.getBeansOfType(OAuth2TokenGenerator.class)).containsOnlyKeys("geradorJwtServico");assertThat(context.getBeansOfType(OAuth2AuthorizationService.class)).containsOnlyKeys("autorizacoesJwtServico");
        assertThat(context.getBeansOfType(org.springframework.security.authentication.AuthenticationManager.class)).containsOnlyKeys("authenticationManager");
        for(String path:List.of("/oauth2/token","/oauth2/authorize","/oauth2/device_authorization","/oauth2/introspect","/oauth2/revoke","/connect/register","/userinfo","/connect/logout","/.well-known/openid-configuration","/login")) {mvc.perform(get(path)).andExpect(status().isUnauthorized());}
        mvc.perform(get("/oauth2/jwks")).andExpect(status().isOk());
        mvc.perform(post("/oauth2/token").header("X-Portal-Service-Request","1").param("grant_type","client_credentials")).andExpect(status().isUnauthorized());
        for(String table:List.of("sessoes","refresh_tokens","contas")) {assertThat(jdbc.queryForObject("SELECT count(*) FROM "+table,Long.class)).isZero();}
    }
    @Test void shouldRejectOversizedMalformedOrMissingSecretsBeforeCryptography() {
        rejeitar(()->autenticar(client.getClientId(),"á".repeat(40),ClientAuthenticationMethod.CLIENT_SECRET_BASIC,"client_credentials",Set.of()),"invalid_client");
        rejeitar(()->auth.autenticar(client.getClientId(),null,ClientAuthenticationMethod.CLIENT_SECRET_BASIC,"client_credentials",Set.of()),"invalid_client");
        rejeitar(()->autenticar(client.getClientId(),secret.trim(),ClientAuthenticationMethod.CLIENT_SECRET_BASIC,"client_credentials",Set.of()),"invalid_client");
    }
}
