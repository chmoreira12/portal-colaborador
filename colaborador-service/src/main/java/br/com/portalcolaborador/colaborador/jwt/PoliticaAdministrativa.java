package br.com.portalcolaborador.colaborador.jwt;

import org.springframework.http.HttpMethod;
import org.springframework.security.authorization.AuthorityAuthorizationManager;
import org.springframework.security.authorization.AuthorizationManager;
import org.springframework.security.web.access.intercept.RequestAuthorizationContext;
import org.springframework.security.web.access.intercept.RequestMatcherDelegatingAuthorizationManager;
import org.springframework.security.web.servlet.util.matcher.PathPatternRequestMatcher;

/** Allowlist administrativa e de consulta própria. Ativação dos handlers permanece na M05. */
public final class PoliticaAdministrativa {
    private PoliticaAdministrativa() { }

    public static AuthorizationManager<RequestAuthorizationContext> permissoes() {
        var paths = PathPatternRequestMatcher.withDefaults();
        var builder = RequestMatcherDelegatingAuthorizationManager.builder();
        for (String recurso : new String[] {"setores", "colaboradores", "gerentes"}) {
            String colecao = "/api/v1/" + recurso;
            builder.add(paths.matcher(HttpMethod.GET, colecao), AuthorityAuthorizationManager.hasRole("GERENTE"));
            builder.add(paths.matcher(HttpMethod.GET, colecao + "/{id}"), AuthorityAuthorizationManager.hasRole("GERENTE"));
            builder.add(paths.matcher(HttpMethod.POST, colecao), AuthorityAuthorizationManager.hasRole("GERENTE"));
        }
        builder.add(paths.matcher(HttpMethod.PUT, "/api/v1/setores/{id}"), AuthorityAuthorizationManager.hasRole("GERENTE"));
        builder.add(paths.matcher(HttpMethod.PATCH, "/api/v1/setores/{id}/situacao"), AuthorityAuthorizationManager.hasRole("GERENTE"));
        builder.add(paths.matcher(HttpMethod.GET, "/api/v1/pessoas/me"),
                AuthorityAuthorizationManager.hasAnyRole("GERENTE", "COLABORADOR"));
        builder.anyRequest().denyAll();
        var politica = builder.build();
        return (authentication, context) -> politica.authorize(authentication, context.getRequest());
    }
}
