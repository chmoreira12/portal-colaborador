package br.com.portalcolaborador.gateway;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.SpringBootTest.WebEnvironment;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.context.ApplicationContext;
import org.springframework.http.MediaType;
import org.springframework.test.web.reactive.server.WebTestClient;
import org.springframework.web.reactive.DispatcherHandler;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest(webEnvironment = WebEnvironment.RANDOM_PORT,
        useMainMethod = SpringBootTest.UseMainMethod.ALWAYS)
class GatewayApplicationTest {
    @LocalServerPort
    int port;
    @Autowired
    ApplicationContext contexto;

    private WebTestClient cliente() {
        return WebTestClient.bindToServer().baseUrl("http://127.0.0.1:" + port).build();
    }

    @Test
    void iniciaComoAplicacaoReativa() {
        assertThat(contexto.getBeansOfType(DispatcherHandler.class)).hasSize(1);
    }

    @Test
    void disponibilizaSomenteHealthOperacionalSemDetalhes() {
        cliente().get().uri("/actuator/health").exchange()
                .expectStatus().isOk()
                .expectBody().jsonPath("$.status").isEqualTo("UP")
                .jsonPath("$.components").doesNotExist();
        cliente().get().uri("/actuator/health/liveness").exchange().expectStatus().isOk();
        cliente().get().uri("/actuator/health/readiness").exchange().expectStatus().isOk();
    }

    @Test
    void naoPublicaRotasDeNegocioOuTecnicas() {
        for (String caminho : new String[]{"/api/v1/pessoas/me", "/internal/v1/sessoes/validacao",
                "/oauth2/token", "/oauth2/jwks", "/actuator/env", "/actuator/gateway/routes", "/actuator"}) {
            cliente().get().uri(caminho).exchange().expectStatus().isNotFound();
        }
        cliente().post().uri("/oauth2/token").contentType(MediaType.APPLICATION_JSON)
                .bodyValue("{}").exchange().expectStatus().isNotFound();
    }
}
