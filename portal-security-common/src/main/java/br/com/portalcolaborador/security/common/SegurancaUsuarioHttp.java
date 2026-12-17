package br.com.portalcolaborador.security.common;
import jakarta.servlet.http.*;
import java.io.IOException;
import org.springframework.context.annotation.*;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.boot.autoconfigure.condition.ConditionalOnWebApplication;
import org.springframework.core.annotation.Order;
import org.springframework.security.authorization.*;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.oauth2.server.resource.web.*;
import org.springframework.security.oauth2.server.resource.web.authentication.*;
import org.springframework.security.web.*;
import org.springframework.security.web.access.intercept.RequestAuthorizationContext;
import org.springframework.security.web.authentication.AuthenticationEntryPointFailureHandler;
import org.springframework.security.web.context.NullSecurityContextRepository;
import org.springframework.security.web.savedrequest.NullRequestCache;
import org.springframework.security.web.util.matcher.*;
import org.springframework.security.web.servlet.util.matcher.PathPatternRequestMatcher;
/** Cadeia de usuário e fechamento de todas as rotas restantes. Nenhuma permissão de negócio ainda. */
@Configuration(proxyBeanMethods=false) @EnableWebSecurity
@ConditionalOnWebApplication(type=ConditionalOnWebApplication.Type.SERVLET)
public class SegurancaUsuarioHttp {
    private final EscritorProblema escritor;
    public SegurancaUsuarioHttp(EscritorProblema escritor){this.escritor=java.util.Objects.requireNonNull(escritor);}
    @FunctionalInterface
    public interface EscritorProblema {
        void enviar(HttpServletRequest req,HttpServletResponse res,int status,String codigo)throws IOException;
    }
    @Bean("permissoesUsuario") AuthorizationManager<RequestAuthorizationContext> permissoesUsuario(){return SingleResultAuthorizationManager.denyAll();}
    @Bean @Order(3) SecurityFilterChain descobertaBloqueada(HttpSecurity http)throws Exception{
        // O configurer7.1 adiciona metadados nativos: manter descoberta fora da cadeia Bearer.
        http.securityMatcher(PathPatternRequestMatcher.withDefaults().matcher(org.springframework.http.HttpMethod.GET,"/.well-known/**"))
            .authorizeHttpRequests(a->a.anyRequest().denyAll()).exceptionHandling(e->e.authenticationEntryPoint(this::rejeitar));
        stateless(http);return http.build();
    }
    @Bean @Order(4) SecurityFilterChain healthTecnico(HttpSecurity http)throws Exception{
        var paths=PathPatternRequestMatcher.withDefaults();
        http.securityMatcher(new OrRequestMatcher(paths.matcher(org.springframework.http.HttpMethod.GET,"/actuator/health"),
            paths.matcher(org.springframework.http.HttpMethod.GET,"/actuator/health/liveness"),paths.matcher(org.springframework.http.HttpMethod.GET,"/actuator/health/readiness")))
            .authorizeHttpRequests(a->a.anyRequest().permitAll());stateless(http);return http.build();
    }
    @Bean @Order(5) SecurityFilterChain usuariosHttp(HttpSecurity http,AutenticacaoJwtUsuario autenticacao,
            @Qualifier("permissoesUsuario") AuthorizationManager<RequestAuthorizationContext> permissoes)throws Exception{
        var resolver=new DefaultBearerTokenResolver();resolver.setAllowUriQueryParameter(false);resolver.setAllowFormEncodedBodyParameter(false);
        var bearer=new BearerTokenAuthenticationConverter();bearer.setBearerTokenResolver(request->{
            if(java.util.Collections.list(request.getHeaders("Authorization")).size()>1){throw new org.springframework.security.oauth2.core.OAuth2AuthenticationException(org.springframework.security.oauth2.server.resource.BearerTokenErrors.invalidRequest("AUTENTICACAO_INVALIDA"));}
            return resolver.resolve(request);
        });
        http.securityMatcher(AnyRequestMatcher.INSTANCE).authorizeHttpRequests(a->a.anyRequest().access(permissoes));stateless(http);
        http.exceptionHandling(e->e.authenticationEntryPoint(this::rejeitar).accessDeniedHandler((req,res,ex)->escritor.enviar(req,res,403,"ACESSO_NEGADO")))
            .oauth2ResourceServer(o->o.authenticationConverter(bearer).authenticationManagerResolver(req->autenticacao::authenticate)
                .authenticationEntryPoint(this::rejeitar).accessDeniedHandler((req,res,ex)->escritor.enviar(req,res,403,"ACESSO_NEGADO"))
                .withObjectPostProcessor(new org.springframework.security.config.ObjectPostProcessor<BearerTokenAuthenticationFilter>(){
                    @Override public <O extends BearerTokenAuthenticationFilter> O postProcess(O filter){
                        var failure=new AuthenticationEntryPointFailureHandler(SegurancaUsuarioHttp.this::rejeitar);failure.setRethrowAuthenticationServiceException(false);
                        filter.setAuthenticationFailureHandler(failure);return filter;
                    }
                }));
        // Apenas sintaxe/presença antes do CSRF; autenticação exclusivamente pelo filtro oficial.
        http.addFilterBefore(new PortadorObrigatorio(bearer,this::rejeitar),org.springframework.security.web.csrf.CsrfFilter.class);
        return http.build();
    }
    private static void stateless(HttpSecurity http)throws Exception{
        http.logout(l->l.disable()).httpBasic(b->b.disable()).formLogin(f->f.disable())
            .sessionManagement(s->s.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
            .securityContext(c->c.securityContextRepository(new NullSecurityContextRepository())).requestCache(c->c.requestCache(new NullRequestCache()));
    }
    private void rejeitar(HttpServletRequest req,HttpServletResponse res,AuthenticationException failure)throws IOException{
        boolean unavailable=failure instanceof org.springframework.security.authentication.AuthenticationServiceException;
        if(!unavailable){res.setHeader("WWW-Authenticate","Bearer");}
        escritor.enviar(req,res,unavailable?503:401,unavailable?"SERVICO_INDISPONIVEL":"AUTENTICACAO_INVALIDA");
    }
    private static final class PortadorObrigatorio extends org.springframework.web.filter.OncePerRequestFilter{
        private final org.springframework.security.web.authentication.AuthenticationConverter converter;
        private final org.springframework.security.web.AuthenticationEntryPoint entryPoint;
        private PortadorObrigatorio(org.springframework.security.web.authentication.AuthenticationConverter converter,org.springframework.security.web.AuthenticationEntryPoint entryPoint){this.converter=converter;this.entryPoint=entryPoint;}
        @Override protected void doFilterInternal(HttpServletRequest req,HttpServletResponse res,jakarta.servlet.FilterChain chain)throws IOException,jakarta.servlet.ServletException{
            try{if(converter.convert(req)==null){entryPoint.commence(req,res,new org.springframework.security.authentication.BadCredentialsException("AUTENTICACAO_INVALIDA"));return;}}
            catch(AuthenticationException invalid){entryPoint.commence(req,res,invalid);return;}
            chain.doFilter(req,res);
        }
    }
}
