package br.com.portalcolaborador.colaborador.exception;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Instant;
import java.util.Date;
import java.util.List;
import java.util.Set;
import java.util.UUID;

import com.github.tomakehurst.wiremock.WireMockServer;
import com.nimbusds.jose.JOSEObjectType;
import com.nimbusds.jose.JWSAlgorithm;
import com.nimbusds.jose.JWSHeader;
import com.nimbusds.jose.crypto.RSASSASigner;
import com.nimbusds.jose.jwk.JWKSet;
import com.nimbusds.jose.jwk.RSAKey;
import com.nimbusds.jose.jwk.gen.RSAKeyGenerator;
import com.nimbusds.jwt.JWTClaimsSet;
import com.nimbusds.jwt.SignedJWT;

import io.micrometer.tracing.Tracer;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.slf4j.MDC;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.micrometer.tracing.test.autoconfigure.AutoConfigureTracing;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.context.annotation.Import;
import org.springframework.security.authorization.AuthorizationDecision;
import org.springframework.security.authorization.AuthorizationManager;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.security.web.access.intercept.RequestAuthorizationContext;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.context.bean.override.convention.TestBean;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.postgresql.PostgreSQLContainer;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

import static org.assertj.core.api.Assertions.assertThat;
import static com.github.tomakehurst.wiremock.client.WireMock.*;
import static com.github.tomakehurst.wiremock.core.WireMockConfiguration.options;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT, properties = {
        "server.tomcat.threads.max=1", "server.tomcat.threads.min-spare=1"
})
@ActiveProfiles("test")
@AutoConfigureTracing
@Import(GlobalExceptionHandlerTest.FixtureController.class)
@ExtendWith(OutputCaptureExtension.class)
@Testcontainers
class CorrelatedLoggingIT {

    @Container
    @ServiceConnection
    static final PostgreSQLContainer postgres = new PostgreSQLContainer("postgres:18.7");

    // Material descartável e integração HTTP isolada neste contexto de teste.
    private static final String SECRET = UUID.randomUUID().toString();
    private static final String SERVICE_TOKEN = UUID.randomUUID().toString();
    private static final RSAKey KEY = gerarChave();
    private static final WireMockServer identidade = iniciarIdentidade();
    private static final Set<String> ROTAS_GET = Set.of(
            "/test/failure", "/test/unavailable", "/test/return", "/test/committed");

    @TestBean(name = "permissoesUsuario", methodName = "politicaTeste", enforceOverride = true)
    AuthorizationManager<RequestAuthorizationContext> permissoes;

    static AuthorizationManager<RequestAuthorizationContext> politicaTeste() {
        return (authentication, context) -> {
            var request = context.getRequest();
            var path = request.getRequestURI();
            boolean fixture = ("GET".equals(request.getMethod()) && ROTAS_GET.contains(path))
                    || ("POST".equals(request.getMethod()) && "/test/body".equals(path));
            return new AuthorizationDecision(fixture
                    && authentication.get() instanceof JwtAuthenticationToken jwt && jwt.isAuthenticated());
        };
    }

    private static RSAKey gerarChave() {
        try {
            return new RSAKeyGenerator(2048).keyID("logging-test").generate();
        } catch (com.nimbusds.jose.JOSEException ex) {
            throw new IllegalStateException("FIXTURE_CRIPTOGRAFICA", ex);
        }
    }

    private static WireMockServer iniciarIdentidade() {
        var server = new WireMockServer(options().dynamicPort());
        server.start();
        server.stubFor(get("/oauth2/jwks").willReturn(okJson(new JWKSet(KEY.toPublicJWK()).toString())));
        server.stubFor(post("/oauth2/token").withBasicAuth("colaborador-service", SECRET)
                .withHeader("X-Portal-Service-Request", equalTo("1"))
                .willReturn(okJson("{\"access_token\":\"" + SERVICE_TOKEN
                        + "\",\"token_type\":\"Bearer\",\"expires_in\":300,\"scope\":\"sessoes:validar\"}")));
        server.stubFor(post("/internal/v1/sessoes/validacao")
                .withHeader("Authorization", equalTo("Bearer " + SERVICE_TOKEN))
                .willReturn(okJson("{\"valida\":true}")));
        return server;
    }

    @DynamicPropertySource
    static void configurarIdentidade(DynamicPropertyRegistry properties) {
        properties.add("portal.identidade.base-url", identidade::baseUrl);
        properties.add("portal.identidade.token-url", () -> identidade.baseUrl() + "/oauth2/token");
        properties.add("portal.identidade.secret", () -> SECRET);
        properties.add("portal.jwt-usuario.jwks-uri", () -> identidade.baseUrl() + "/oauth2/jwks");
    }

    @AfterAll
    static void encerrarIdentidade() {
        identidade.stop();
    }

    private String token;

    @BeforeEach
    void emitirToken() throws com.nimbusds.jose.JOSEException {
        var agora = Instant.now();
        var claims = new JWTClaimsSet.Builder().issuer("https://identity.example.com")
                .audience("portal-api").subject(UUID.randomUUID().toString())
                .jwtID(UUID.randomUUID().toString()).claim("sid", UUID.randomUUID().toString())
                .claim("roles", List.of("GERENTE")).issueTime(Date.from(agora))
                .expirationTime(Date.from(agora.plusSeconds(300))).build();
        var jwt = new SignedJWT(new JWSHeader.Builder(JWSAlgorithm.RS256)
                .type(new JOSEObjectType("at+jwt")).keyID(KEY.getKeyID()).build(), claims);
        jwt.sign(new RSASSASigner(KEY));
        token = jwt.serialize();
    }

    private final JsonMapper json = JsonMapper.builder().build();

    @LocalServerPort
    private int port;

    @Autowired
    private Tracer tracer;

    @Test
    void shouldGenerateRealIdsAndCorrelateIndependentRequests(CapturedOutput output) throws Exception {
        try (var client = HttpClient.newHttpClient()) {
            var first = client.send(request("/test/failure").GET().build(), HttpResponse.BodyHandlers.ofString());
            var second = client.send(request("/test/failure").GET().build(), HttpResponse.BodyHandlers.ofString());
            assertThat(first.statusCode()).isEqualTo(500);
            assertThat(second.statusCode()).isEqualTo(500);
            var firstTrace = json.readTree(first.body()).path("traceId").asText();
            var secondTrace = json.readTree(second.body()).path("traceId").asText();
            assertThat(firstTrace).matches("[0-9a-f]{32}").isNotEqualTo("0".repeat(32));
            assertThat(secondTrace).matches("[0-9a-f]{32}").isNotEqualTo(firstTrace);
            var firstLog = correlatedLog(output, firstTrace);
            var secondLog = correlatedLog(output, secondTrace);
            assertThat(firstLog.path("spanId").asText()).isNotEqualTo(secondLog.path("spanId").asText());
            assertThat(firstLog.at("/process/thread/name").asText())
                    .isEqualTo(secondLog.at("/process/thread/name").asText());
            assertThat(tracer.currentSpan()).isNull();
            assertThat(MDC.get("traceId")).isNull();
            assertThat(MDC.get("spanId")).isNull();
        }
    }

    @Test
    void shouldConsumeW3cTraceContextWithoutLeakingItToNextRequest(CapturedOutput output) throws Exception {
        var incomingTrace = "1234567890abcdef1234567890abcdef";
        var incomingSpan = "1234567890abcdef";
        try (var client = HttpClient.newHttpClient()) {
            var continued = client.send(request("/test/failure")
                    .header("traceparent", "00-" + incomingTrace + "-" + incomingSpan + "-01")
                    .GET().build(), HttpResponse.BodyHandlers.ofString());
            assertThat(continued.statusCode()).isEqualTo(500);
            assertThat(json.readTree(continued.body()).path("traceId").asText()).isEqualTo(incomingTrace);
            var continuedLog = correlatedLog(output, incomingTrace);
            assertThat(continuedLog.path("spanId").asText()).isNotEqualTo(incomingSpan);

            var independent = client.send(request("/test/failure").GET().build(), HttpResponse.BodyHandlers.ofString());
            assertThat(independent.statusCode()).isEqualTo(500);
            var nextTrace = json.readTree(independent.body()).path("traceId").asText();
            assertThat(nextTrace).matches("[0-9a-f]{32}").isNotEqualTo(incomingTrace);
            var independentLog = correlatedLog(output, nextTrace);
            assertThat(independentLog.at("/process/thread/name").asText())
                    .isEqualTo(continuedLog.at("/process/thread/name").asText());
        }
    }

    @Test
    void shouldKeepErrorLogsAndCommittedResponsesFreeOfSensitiveData(CapturedOutput output) throws Exception {
        try (var client = HttpClient.newHttpClient()) {
            for (var path : List.of("/test/failure", "/test/unavailable", "/test/return")) {
                var response = client.send(request(path + "?token=segredo-na-query").GET().build(),
                        HttpResponse.BodyHandlers.ofString());
                assertThat(response.statusCode()).isGreaterThanOrEqualTo(500);
                assertThat(response.body()).doesNotContain("interno-ficticio", "SELECT", "segredo");
                correlatedLog(output, json.readTree(response.body()).path("traceId").asText());
            }
            for (var body : List.of("{\"nome\":\"\",\"email\":\"dado-pessoal-ficticio\"}",
                    "{\"nome\":\"dado-pessoal-ficticio\",")) {
                var response = client.send(request("/test/body").header("Content-Type", "application/json")
                        .POST(HttpRequest.BodyPublishers.ofString(body)).build(), HttpResponse.BodyHandlers.ofString());
                assertThat(response.statusCode()).isEqualTo(400);
                assertThat(response.body()).doesNotContain("interno-ficticio", "SELECT", "dado-pessoal-ficticio");
                assertThat(json.readTree(response.body()).path("traceId").asText()).matches("[0-9a-f]{32}");
            }
            var committed = client.send(request("/test/committed").GET().build(), HttpResponse.BodyHandlers.ofString());
            assertThat(committed.statusCode()).isEqualTo(200);
            assertThat(committed.body()).isEqualTo("resposta iniciada");
            var logs = applicationLogs(output);
            assertThat(logs).anySatisfy(event -> {
                assertThat(event.path("codigo").asText()).isEqualTo("RESPOSTA_COMPROMETIDA");
                assertStructuredCorrelation(event);
                assertThat(event.at("/log/level").asText()).isEqualTo("WARN");
            });
            assertThat(output.getAll()).doesNotContain("interno-ficticio", "SELECT senha", "token=segredo",
                    "dado-pessoal-ficticio", "segredo-na-query", "credencial-ficticia", token, SECRET, SERVICE_TOKEN,
                    "Response already committed. Ignoring:");
        }
    }

    @Test
    void shouldKeepSecurityOutsideAuthorizedLoggingFixtures() throws Exception {
        try (var client = HttpClient.newHttpClient()) {
            var invalid = client.send(request("/test/failure")
                    .setHeader("Authorization", "Bearer credencial-ficticia").GET().build(),
                    HttpResponse.BodyHandlers.ofString());
            assertThat(invalid.statusCode()).isEqualTo(401);
            assertThat(invalid.body()).doesNotContain("credencial-ficticia");
            var outside = client.send(request("/api/v1/setores").GET().build(),
                    HttpResponse.BodyHandlers.ofString());
            assertThat(outside.statusCode()).isEqualTo(403);
        }
    }

    private HttpRequest.Builder request(String path) {
        return HttpRequest.newBuilder(URI.create("http://127.0.0.1:" + port + path))
                .header("Accept", "application/problem+json")
                .header("Authorization", "Bearer " + token);
    }

    private JsonNode correlatedLog(CapturedOutput output, String traceId) {
        var matches = applicationLogs(output).stream()
                .filter(event -> event.path("traceId").asText().equals(traceId)).toList();
        assertThat(matches).hasSize(1);
        var event = matches.getFirst();
        assertStructuredCorrelation(event);
        assertThat(event.at("/log/level").asText()).isEqualTo("ERROR");
        assertThat(event.path("codigo").asText()).isIn("ERRO_INTERNO", "SERVICO_INDISPONIVEL");
        return event;
    }

    private List<JsonNode> applicationLogs(CapturedOutput output) {
        return output.getAll().lines().filter(line -> line.startsWith("{\"@timestamp\""))
                .map(json::readTree)
                .filter(event -> event.at("/log/logger").asText().equals(GlobalExceptionHandler.class.getName()))
                .toList();
    }

    private void assertStructuredCorrelation(JsonNode event) {
        assertThat(event.at("/ecs/version").asText()).isNotBlank();
        assertThat(event.at("/service/name").asText()).isEqualTo("colaborador-service");
        assertThat(event.path("@timestamp").asText()).endsWith("Z");
        assertThat(Instant.parse(event.path("@timestamp").asText())).isNotNull();
        assertThat(event.path("traceId").asText()).matches("[0-9a-f]{32}");
        assertThat(event.path("spanId").asText()).matches("[0-9a-f]{16}").isNotEqualTo("0".repeat(16));
        assertThat(event.has("error")).isFalse();
        assertThat(event.toString()).doesNotContain("credencial-ficticia", token, SECRET, SERVICE_TOKEN,
                "interno-ficticio", "dado-pessoal-ficticio");
    }
}
