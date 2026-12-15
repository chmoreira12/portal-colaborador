package br.com.portalcolaborador.identidade.oauth2;
import java.util.*;
import java.io.IOException;
import jakarta.servlet.http.*;
import org.springframework.context.annotation.*;
import org.springframework.core.annotation.Order;
import org.springframework.boot.autoconfigure.condition.ConditionalOnWebApplication;
import org.springframework.security.authentication.AuthenticationProvider;
import org.springframework.security.core.Authentication;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.context.NullSecurityContextRepository;
import org.springframework.security.web.savedrequest.NullRequestCache;
import org.springframework.security.web.servlet.util.matcher.PathPatternRequestMatcher;
import org.springframework.security.web.util.matcher.OrRequestMatcher;
import org.springframework.security.oauth2.core.*;
import org.springframework.security.oauth2.server.authorization.authentication.*;
import org.springframework.security.oauth2.server.authorization.web.authentication.*;
import org.springframework.security.oauth2.server.authorization.token.JwtGenerator;
@Configuration(proxyBeanMethods=false) @EnableWebSecurity
@ConditionalOnWebApplication(type=ConditionalOnWebApplication.Type.SERVLET)
public class SegurancaAuthorizationServer {
    @Bean @Order(1) SecurityFilterChain servidorOAuth(HttpSecurity http,ClientesServico clientes,AutenticacaoClientes auth,
            EmissaoServico emissao,AutorizacoesJwtServico service,JwtGenerator generator,org.springframework.core.env.Environment env) throws Exception {
        var post=PathPatternRequestMatcher.withDefaults().matcher(org.springframework.http.HttpMethod.POST,"/oauth2/token");
        var jwks=PathPatternRequestMatcher.withDefaults().matcher(org.springframework.http.HttpMethod.GET,"/oauth2/jwks");
        AuthenticationProvider authentication=new AuthenticationProvider() {
            @Override public boolean supports(Class<?> type) {return OAuth2ClientAuthenticationToken.class.isAssignableFrom(type);}
            @Override public Authentication authenticate(Authentication input) {return auth.autenticarEndpoint(input);}
        };
        var nativeGrant=new OAuth2ClientCredentialsAuthenticationProvider(service,generator);
        AuthenticationProvider grant=new AuthenticationProvider() {
            @Override public boolean supports(Class<?> type) {return OAuth2ClientCredentialsAuthenticationToken.class.isAssignableFrom(type);}
            @Override public Authentication authenticate(Authentication input) {
                try {return emissao.emitir((OAuth2ClientCredentialsAuthenticationToken)input,nativeGrant);}
                catch(OAuth2AuthenticationException rejected){throw new OAuth2AuthenticationException(new OAuth2Error(rejected.getError().getErrorCode()));}
                catch(RuntimeException failure){throw new OAuth2AuthenticationException(new OAuth2Error("server_error"));}
            }
        };
        http.securityMatcher(new OrRequestMatcher(post,jwks)).authorizeHttpRequests(a->a.requestMatchers(jwks).permitAll().anyRequest().authenticated())
            .sessionManagement(s->s.sessionCreationPolicy(SessionCreationPolicy.STATELESS)).securityContext(c->c.securityContextRepository(new NullSecurityContextRepository()))
            .requestCache(c->c.requestCache(new NullRequestCache())).csrf(c->c.ignoringRequestMatchers(post))
            .exceptionHandling(e->e.authenticationEntryPoint((req,res,ex)->erro(res,"invalid_client")))
            .oauth2AuthorizationServer(server->server.registeredClientRepository(clientes).authorizationService(service).tokenGenerator(generator)
                .clientAuthentication(c->c.authenticationConverters(v->{v.clear();v.add(request->{
                        var grants=request.getParameterValues("grant_type");
                        if(grants==null || grants.length!=1 || !"client_credentials".equals(grants[0])) {throw new OAuth2AuthenticationException(new OAuth2Error("unsupported_grant_type"));}
                        if(request.getParameter("client_secret")!=null) {throw new OAuth2AuthenticationException(new OAuth2Error("invalid_client"));}
                        return new ClientSecretBasicAuthenticationConverter().convert(request);
                    });})
                    .authenticationProviders(v->{v.clear();v.add(authentication);}).errorResponseHandler((req,res,ex)->erro(res,ex instanceof OAuth2AuthenticationException o?o.getError().getErrorCode():"server_error")))
                .tokenEndpoint(t->t.accessTokenRequestConverters(v->{v.clear();v.add(new OAuth2ClientCredentialsAuthenticationConverter());})
                    .authenticationProviders(v->{v.clear();v.add(grant);}).errorResponseHandler((req,res,ex)->erro(res,ex instanceof OAuth2AuthenticationException o?o.getError().getErrorCode():"server_error"))));
        http.addFilterBefore(new TransporteServico(env),org.springframework.security.web.context.SecurityContextHolderFilter.class);
        return http.build();
    }
    private static void erro(HttpServletResponse response,String input) throws IOException {
        String code=Set.of("invalid_client","invalid_request","unsupported_grant_type","invalid_scope","unauthorized_client").contains(input)?input:"server_error";
        response.setStatus(code.equals("invalid_client")?401:code.equals("server_error")?503:400);
        if(code.equals("invalid_client")){response.setHeader("WWW-Authenticate","Basic realm=\"oauth2\"");}
        response.setHeader("Cache-Control","no-store");response.setHeader("Pragma","no-cache");response.setContentType("application/json");
        response.getWriter().write("{\"error\":\""+code+"\",\"error_description\":\"SOLICITACAO_OAUTH2_REJEITADA\"}");
    }
}
