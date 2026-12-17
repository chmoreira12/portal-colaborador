package br.com.portalcolaborador.gateway;

import java.net.URI;
import java.util.concurrent.atomic.AtomicInteger;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.cloud.gateway.route.RouteLocator;
import org.springframework.cloud.gateway.route.builder.RouteLocatorBuilder;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpMethod;
import org.springframework.test.web.reactive.server.WebTestClient;

import reactor.netty.DisposableServer;
import reactor.netty.http.server.HttpServer;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT,
        useMainMethod = SpringBootTest.UseMainMethod.ALWAYS)
@Import(RotasCandidatasTest.DestinosDeTeste.class)
class RotasCandidatasTest {
    private static final String ID = "76b986de-826f-4290-a7f2-4b9d6718e530";
    @LocalServerPort
    int porta;
    @Autowired
    AtomicInteger chamadas;

    private WebTestClient cliente() {
        return WebTestClient.bindToServer().baseUrl("http://127.0.0.1:" + porta).build();
    }

    @Test
    void encaminhaOperacoesDeIdentidadeSemAlterarMetodoOuCaminho() {
        verificar(HttpMethod.GET, "/api/v1/auth/csrf", "identidade");
        for (String rota : new String[]{"login", "refresh", "logout", "logout-all", "ativacao", "convites/reenvio"}) {
            verificar(HttpMethod.POST, "/api/v1/auth/" + rota, "identidade");
        }
    }

    @Test
    void encaminhaOperacoesCadastraisPreparadas() {
        for (String colecao : new String[]{"setores", "colaboradores", "gerentes"}) {
            String base = "/api/v1/" + colecao;
            verificar(HttpMethod.GET, base, "cadastro");
            verificar(HttpMethod.GET, base + "/" + ID, "cadastro");
            verificar(HttpMethod.POST, base, "cadastro");
        }
        verificar(HttpMethod.GET, "/api/v1/pessoas/me", "cadastro");
        verificar(HttpMethod.PUT, "/api/v1/setores/" + ID, "cadastro");
        verificar(HttpMethod.PATCH, "/api/v1/setores/" + ID + "/situacao", "cadastro");
    }

    @Test
    void preservaQueryECorpoDoComando() {
        String caminho = "/api/v1/setores?page=1&size=10";
        verificar(HttpMethod.GET, caminho, "cadastro");
        cliente().post().uri("/api/v1/auth/login")
                .bodyValue("fixture-sem-credenciais")
                .exchange().expectStatus().isOk()
                .expectBody(String.class).isEqualTo("identidade:POST:/api/v1/auth/login:fixture-sem-credenciais");
    }

    @Test
    void naoEncaminhaRotasInternasFuturasOuMetodosNaoPermitidos() {
        int antes = chamadas.get();
        negar(HttpMethod.POST, "/internal/v1/sessoes/validacao");
        negar(HttpMethod.POST, "/oauth2/token");
        negar(HttpMethod.GET, "/oauth2/jwks");
        negar(HttpMethod.GET, "/actuator/gateway/routes");
        negar(HttpMethod.GET, "/actuator/env");
        negar(HttpMethod.POST, "/api/v1/auth/recuperacao-senha");
        negar(HttpMethod.POST, "/api/v1/auth/recuperacao-senha/confirmacao");
        negar(HttpMethod.POST, "/api/v1/auth/alteracao-senha");
        negar(HttpMethod.POST, "/api/v1/auth/reautenticacao");
        negar(HttpMethod.PUT, "/api/v1/gerentes/me");
        negar(HttpMethod.PUT, "/api/v1/colaboradores/" + ID);
        negar(HttpMethod.PATCH, "/api/v1/gerentes/" + ID + "/situacao");
        negar(HttpMethod.GET, "/api/v1/operacoes/" + ID);
        negar(HttpMethod.GET, "/api/v1/auth/login");
        negar(HttpMethod.DELETE, "/api/v1/setores/" + ID);
        negar(HttpMethod.GET, "/api/v1/setores/nao-uuid");
        negar(HttpMethod.GET, "/api/v1/setores/" + ID + "/extra");
        negar(HttpMethod.GET, "/api/v1/pessoas/me/");
        negar(HttpMethod.GET, "/api/v1/pessoas/me;extra");
        negar(HttpMethod.GET, "/api/v1/pessoas/%6de");
        assertThat(chamadas.get()).isEqualTo(antes);
    }

    private void verificar(HttpMethod metodo, String caminho, String servico) {
        cliente().method(metodo).uri(URI.create("http://127.0.0.1:" + porta + caminho)).exchange()
                .expectStatus().isOk().expectBody(String.class)
                .isEqualTo(servico + ":" + metodo.name() + ":" + caminho + ":");
    }

    private void negar(HttpMethod metodo, String caminho) {
        cliente().method(metodo).uri(URI.create("http://127.0.0.1:" + porta + caminho)).exchange().expectStatus().isNotFound();
    }

    @TestConfiguration(proxyBeanMethods = false)
    static class DestinosDeTeste {
        @Bean
        AtomicInteger chamadas() {
            return new AtomicInteger();
        }

        @Bean(destroyMethod = "disposeNow")
        DisposableServer identidade(AtomicInteger chamadas) {
            return servidor("identidade", chamadas);
        }

        @Bean(destroyMethod = "disposeNow")
        DisposableServer cadastro(AtomicInteger chamadas) {
            return servidor("cadastro", chamadas);
        }

        @Bean
        RouteLocator rotasIdentidade(RouteLocatorBuilder builder, @Qualifier("identidade") DisposableServer servidor) {
            return RotasCandidatas.identidade(builder, URI.create("http://127.0.0.1:" + servidor.port()));
        }

        @Bean
        RouteLocator rotasCadastro(RouteLocatorBuilder builder, @Qualifier("cadastro") DisposableServer servidor) {
            return RotasCandidatas.cadastro(builder, URI.create("http://127.0.0.1:" + servidor.port()));
        }

        private static DisposableServer servidor(String nome, AtomicInteger chamadas) {
            return HttpServer.create().host("127.0.0.1").port(0)
                    .handle((request, response) -> {
                        chamadas.incrementAndGet();
                        return response.sendString(request.receive().aggregate().asString()
                                .defaultIfEmpty("")
                                .map(corpo -> nome + ":" + request.method().name()
                                        + ":" + request.uri() + ":" + corpo));
                    }).bindNow();
        }
    }
}
