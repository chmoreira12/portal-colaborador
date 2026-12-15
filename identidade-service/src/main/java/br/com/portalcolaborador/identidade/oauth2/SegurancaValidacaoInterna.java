package br.com.portalcolaborador.identidade.oauth2;
import org.springframework.context.annotation.*;
import org.springframework.core.annotation.Order;
import org.springframework.boot.autoconfigure.condition.ConditionalOnWebApplication;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.authorization.AuthorizationDecision;
import org.springframework.security.oauth2.jwt.*;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.context.NullSecurityContextRepository;
import org.springframework.security.web.savedrequest.NullRequestCache;
import org.springframework.security.web.servlet.util.matcher.PathPatternRequestMatcher;
import br.com.portalcolaborador.identidade.interno.ProblemasInternos;
@Configuration(proxyBeanMethods=false)
@ConditionalOnWebApplication(type=ConditionalOnWebApplication.Type.SERVLET)
public class SegurancaValidacaoInterna {
    @Bean @Order(2) SecurityFilterChain validacaoInterna(HttpSecurity http,JwtDecoder decoder,PoliticaServico config,org.springframework.core.env.Environment env)throws Exception {
        var endpoint=PathPatternRequestMatcher.withDefaults().matcher(org.springframework.http.HttpMethod.POST,"/internal/v1/sessoes/validacao");
        http.securityMatcher(endpoint).sessionManagement(s->s.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
            .securityContext(c->c.securityContextRepository(new NullSecurityContextRepository())).requestCache(c->c.requestCache(new NullRequestCache()))
            .csrf(c->c.ignoringRequestMatchers(endpoint))
            .authorizeHttpRequests(a->a.anyRequest().access((authentication,context)->{
                var auth=authentication.get();boolean granted=auth instanceof JwtAuthenticationToken jwt && config.clienteValidacao().equals(jwt.getToken().getSubject())
                    && auth.getAuthorities().stream().anyMatch(g->g.getAuthority().equals("SCOPE_sessoes:validar"));return new AuthorizationDecision(granted);
            })).oauth2ResourceServer(o->o.jwt(j->j.decoder(decoder))
                .authenticationEntryPoint(SegurancaValidacaoInterna::rejeitar)
                .withObjectPostProcessor(new org.springframework.security.config.ObjectPostProcessor<org.springframework.security.oauth2.server.resource.web.authentication.BearerTokenAuthenticationFilter>() {
                    @Override public <O extends org.springframework.security.oauth2.server.resource.web.authentication.BearerTokenAuthenticationFilter> O postProcess(O filter) {
                        var failure=new org.springframework.security.web.authentication.AuthenticationEntryPointFailureHandler(SegurancaValidacaoInterna::rejeitar);
                        failure.setRethrowAuthenticationServiceException(false);filter.setAuthenticationFailureHandler(failure);return filter;
                    }
                }).accessDeniedHandler((req,res,ex)->ProblemasInternos.enviar(req,res,403,"ACESSO_NEGADO")));
        http.addFilterBefore(new TransporteServico(env),org.springframework.security.web.context.SecurityContextHolderFilter.class);return http.build();
    }
    private static void rejeitar(jakarta.servlet.http.HttpServletRequest req,jakarta.servlet.http.HttpServletResponse res,org.springframework.security.core.AuthenticationException ex)throws java.io.IOException {
        boolean unavailable=false;
        for(Throwable cause=ex;cause!=null;cause=cause.getCause()) {if(cause instanceof JwtServicoIndisponivelException){unavailable=true;break;}}
        if(!unavailable){res.setHeader("WWW-Authenticate","Bearer");}
        ProblemasInternos.enviar(req,res,unavailable?503:401,unavailable?"SERVICO_INDISPONIVEL":"CREDENCIAL_SERVICO_INVALIDA");
    }
}
