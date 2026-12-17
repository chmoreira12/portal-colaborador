package br.com.portalcolaborador.gateway;

import java.net.URI;
import java.util.regex.Pattern;

import org.springframework.cloud.gateway.route.RouteLocator;
import org.springframework.cloud.gateway.route.builder.RouteLocatorBuilder;
import org.springframework.http.HttpMethod;

/**
 * Catálogo de rotas por marco. Não é um componente: o registro produtivo
 * somente ocorrerá com as respectivas funcionalidades e segurança aprovadas.
 */
final class RotasCandidatas {
    private static final String API = "/api/v1";
    private static final String UUID = "[0-9a-fA-F]{8}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{12}";

    private RotasCandidatas() {
    }

    static RouteLocator identidade(RouteLocatorBuilder builder, URI destino) {
        var rotas = builder.routes();
        adicionar(rotas, "identidade-csrf", HttpMethod.GET, API + "/auth/csrf", destino);
        adicionar(rotas, "identidade-autenticacao", HttpMethod.POST,
                API + "/auth/(?:login|refresh|logout|logout-all|ativacao|convites/reenvio)", destino);
        return rotas.build();
    }

    static RouteLocator cadastro(RouteLocatorBuilder builder, URI destino) {
        var rotas = builder.routes();
        String colecoes = API + "/(?:setores|colaboradores|gerentes)";
        adicionar(rotas, "cadastro-consulta", HttpMethod.GET,
                "(?:" + colecoes + "(?:/" + UUID + ")?|" + API + "/pessoas/me)", destino);
        adicionar(rotas, "cadastro-criacao", HttpMethod.POST, colecoes, destino);
        adicionar(rotas, "cadastro-setor-alteracao", HttpMethod.PUT, API + "/setores/" + UUID, destino);
        adicionar(rotas, "cadastro-setor-situacao", HttpMethod.PATCH,
                API + "/setores/" + UUID + "/situacao", destino);
        return rotas.build();
    }

    private static void adicionar(RouteLocatorBuilder.Builder rotas, String id, HttpMethod metodo,
                                  String caminho, URI destino) {
        Pattern permitido = Pattern.compile(caminho);
        rotas.route(id, r -> r.method(metodo)
                .and().predicate(exchange -> permitido.matcher(exchange.getRequest().getURI().getRawPath()).matches())
                .uri(destino));
    }
}
