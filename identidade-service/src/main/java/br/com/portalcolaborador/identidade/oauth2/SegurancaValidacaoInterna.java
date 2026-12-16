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
    @Bean @Order(2) SecurityFilterChain validacaoInterna(HttpSecurity http,@org.springframework.beans.factory.annotation.Qualifier("decoderServico") JwtDecoder decoder,PoliticaServico config,org.springframework.core.env.Environment env)throws Exception {
        var bearer=new org.springframework.security.oauth2.server.resource.web.authentication.BearerTokenAuthenticationConverter();
        var resolver=new org.springframework.security.oauth2.server.resource.web.DefaultBearerTokenResolver();
        resolver.setAllowUriQueryParameter(false);resolver.setAllowFormEncodedBodyParameter(false);bearer.setBearerTokenResolver(resolver);
        var endpoint=PathPatternRequestMatcher.withDefaults().matcher(org.springframework.http.HttpMethod.POST,"/internal/v1/sessoes/validacao");
        http.securityMatcher(endpoint).sessionManagement(s->s.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
            .securityContext(c->c.securityContextRepository(new NullSecurityContextRepository())).requestCache(c->c.requestCache(new NullRequestCache()))
            .authorizeHttpRequests(a->a.anyRequest().access((authentication,context)->{
                var auth=authentication.get();boolean granted=auth instanceof JwtAuthenticationToken jwt && config.clienteValidacao().equals(jwt.getToken().getSubject())
                    && auth.getAuthorities().stream().anyMatch(g->g.getAuthority().equals("SCOPE_sessoes:validar"));return new AuthorizationDecision(granted);
            })).oauth2ResourceServer(o->o.authenticationConverter(bearer).jwt(j->j.decoder(decoder).jwtAuthenticationConverter(new org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationConverter()))
                .authenticationEntryPoint(SegurancaValidacaoInterna::rejeitar)
                .withObjectPostProcessor(new org.springframework.security.config.ObjectPostProcessor<org.springframework.security.oauth2.server.resource.web.authentication.BearerTokenAuthenticationFilter>() {
                    @Override public <O extends org.springframework.security.oauth2.server.resource.web.authentication.BearerTokenAuthenticationFilter> O postProcess(O filter) {
                        var failure=new org.springframework.security.web.authentication.AuthenticationEntryPointFailureHandler(SegurancaValidacaoInterna::rejeitar);
                        failure.setRethrowAuthenticationServiceException(false);filter.setAuthenticationFailureHandler(failure);return filter;
                    }
                }).accessDeniedHandler((req,res,ex)->ProblemasInternos.enviar(req,res,403,"ACESSO_NEGADO")));
        http.addFilterBefore(new CredencialBearerObrigatoria(bearer),org.springframework.security.web.csrf.CsrfFilter.class);
        http.addFilterBefore(new TransporteServico(env,false),org.springframework.security.web.context.SecurityContextHolderFilter.class);return http.build();
    }
    /** Somente presença/sintaxe: a autenticação continua no Resource Server após o CsrfFilter. */
    private static final class CredencialBearerObrigatoria extends org.springframework.web.filter.OncePerRequestFilter {
        private final org.springframework.security.web.authentication.AuthenticationConverter converter;
        private CredencialBearerObrigatoria(org.springframework.security.web.authentication.AuthenticationConverter converter){this.converter=converter;}
        @Override protected void doFilterInternal(jakarta.servlet.http.HttpServletRequest req,jakarta.servlet.http.HttpServletResponse res,jakarta.servlet.FilterChain chain)throws java.io.IOException,jakarta.servlet.ServletException {
            try {
                if(converter.convert(req)==null){rejeitar(req,res,new org.springframework.security.authentication.BadCredentialsException("CREDENCIAL_SERVICO_INVALIDA"));return;}
            }catch(org.springframework.security.core.AuthenticationException invalid){rejeitar(req,res,invalid);return;}
            chain.doFilter(req,res);
        }
    }
    private static void rejeitar(jakarta.servlet.http.HttpServletRequest req,jakarta.servlet.http.HttpServletResponse res,org.springframework.security.core.AuthenticationException ex)throws java.io.IOException {
        boolean unavailable=false;
        for(Throwable cause=ex;cause!=null;cause=cause.getCause()) {if(cause instanceof JwtServicoIndisponivelException){unavailable=true;break;}}
        if(!unavailable){res.setHeader("WWW-Authenticate","Bearer");}
        ProblemasInternos.enviar(req,res,unavailable?503:401,unavailable?"SERVICO_INDISPONIVEL":"CREDENCIAL_SERVICO_INVALIDA");
    }
}
