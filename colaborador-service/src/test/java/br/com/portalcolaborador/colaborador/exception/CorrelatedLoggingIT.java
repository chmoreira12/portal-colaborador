package br.com.portalcolaborador.colaborador.exception;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Instant;
import java.util.List;

import io.micrometer.tracing.Tracer;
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
import org.springframework.test.context.ActiveProfiles;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.postgresql.PostgreSQLContainer;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

import static org.assertj.core.api.Assertions.assertThat;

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
                    "dado-pessoal-ficticio", "segredo-na-query", "credencial-ficticia", "Response already committed. Ignoring:");
        }
    }

    private HttpRequest.Builder request(String path) {
        return HttpRequest.newBuilder(URI.create("http://127.0.0.1:" + port + path))
                .header("Accept", "application/problem+json")
                .header("Authorization", "Bearer credencial-ficticia");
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
        assertThat(event.toString()).doesNotContain("credencial-ficticia", "interno-ficticio", "dado-pessoal-ficticio");
    }
}
