package br.com.portalcolaborador.colaborador.identidade;

import java.time.*;
import java.util.*;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.locks.ReentrantLock;
import org.springframework.http.client.*;
import org.springframework.http.converter.FormHttpMessageConverter;
import org.springframework.security.oauth2.client.*;
import org.springframework.security.oauth2.client.endpoint.*;
import org.springframework.security.oauth2.client.http.OAuth2ErrorResponseErrorHandler;
import org.springframework.security.oauth2.client.registration.*;
import org.springframework.security.oauth2.core.*;
import org.springframework.security.oauth2.core.endpoint.*;
import org.springframework.security.oauth2.core.http.converter.OAuth2AccessTokenResponseHttpMessageConverter;
import org.springframework.web.client.*;
import org.springframework.web.client.support.RestClientAdapter;
import org.springframework.web.service.invoker.HttpServiceProxyFactory;

/** Cache exclusivamente de credencial da aplicação, nunca de autorização de usuário. */
public final class ClienteIdentidade implements AutoCloseable {
    private static final String REGISTRATION="identidade";
    private final ReentrantLock emissao=new ReentrantLock();
    private final OAuth2AuthorizedClientService storage;
    private final AuthorizedClientServiceOAuth2AuthorizedClientManager manager;
    private final IdentidadeProperties config;
    private final ValidacaoSessao contrato;
    private final java.net.http.HttpClient transporte;
    private final io.micrometer.core.instrument.MeterRegistry metrics;

    public ClienteIdentidade(IdentidadeProperties config,Clock clock,io.micrometer.core.instrument.MeterRegistry metrics) {
        this(config,clock,metrics,RestClient.builder());
    }
    public ClienteIdentidade(IdentidadeProperties config,Clock clock,io.micrometer.core.instrument.MeterRegistry metrics,RestClient.Builder builder) {
        this.config=config;this.metrics=metrics;
        transporte=java.net.http.HttpClient.newBuilder().connectTimeout(config.conexao()).followRedirects(java.net.http.HttpClient.Redirect.NEVER).build();
        var tokenFactory=new JdkClientHttpRequestFactory(transporte);tokenFactory.setReadTimeout(config.tokenTimeout());
        var converter=new OAuth2AccessTokenResponseHttpMessageConverter();var nativeConverter=new DefaultMapOAuth2AccessTokenResponseConverter();
        converter.setAccessTokenResponseConverter(values->{
            Object expires=values.get("expires_in"),token=values.get("access_token");long seconds;
            try{seconds=Long.parseLong(String.valueOf(expires));}catch(NumberFormatException invalid){throw oauthInvalid();}
            if(!(token instanceof String text) || text.isBlank() || text.length()>16384 || seconds<=0 || seconds>300
                    || !"Bearer".equalsIgnoreCase(String.valueOf(values.get("token_type"))) || values.containsKey("refresh_token")) {throw oauthInvalid();}
            return nativeConverter.convert(values);
        });
        var tokenRest=builder.clone().defaultHeader("X-Portal-Service-Request","1").requestFactory(tokenFactory).configureMessageConverters(c->c.disableDefaults().addCustomConverter(new FormHttpMessageConverter()).addCustomConverter(converter))
            .defaultStatusHandler(new OAuth2ErrorResponseErrorHandler()).build();
        var tokenClient=new RestClientClientCredentialsTokenResponseClient();tokenClient.setRestClient(tokenRest);
        var registration=ClientRegistration.withRegistrationId(REGISTRATION).clientId(config.clientId()).clientSecret(config.secret())
            .clientAuthenticationMethod(ClientAuthenticationMethod.CLIENT_SECRET_BASIC).authorizationGrantType(AuthorizationGrantType.CLIENT_CREDENTIALS)
            .tokenUri(config.tokenUrl().toString()).scope(config.scope()).build();
        var registrations=new InMemoryClientRegistrationRepository(registration);storage=new InMemoryOAuth2AuthorizedClientService(registrations);
        manager=new AuthorizedClientServiceOAuth2AuthorizedClientManager(registrations,storage);
        var provider=new ClientCredentialsOAuth2AuthorizedClientProvider();provider.setClock(clock);provider.setClockSkew(config.margemToken());provider.setAccessTokenResponseClient(tokenClient);manager.setAuthorizedClientProvider(provider);
        var resourceFactory=new JdkClientHttpRequestFactory(transporte);resourceFactory.setReadTimeout(config.resposta());
        var mapper=tools.jackson.databind.json.JsonMapper.builder().enable(tools.jackson.databind.DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES)
            .disable(tools.jackson.databind.MapperFeature.ALLOW_COERCION_OF_SCALARS).build();
        var resource=builder.clone().baseUrl(config.baseUrl().toString()).requestFactory(resourceFactory)
            .configureMessageConverters(c->c.disableDefaults().addCustomConverter(new org.springframework.http.converter.json.JacksonJsonHttpMessageConverter(mapper)))
            .requestInterceptor((request,body,execution)->{
                if(!request.getURI().equals(config.baseUrl().resolve("/internal/v1/sessoes/validacao"))) {throw new IdentidadeIndisponivelException();}
                request.getHeaders().setBearerAuth(token());
                var response=execution.execute(request,body);
                if(response.getStatusCode().value()!=200){try(response){int status=response.getStatusCode().value();boolean credencial=status==401 || status==403;
                    if(credencial){invalidar();}throw new FalhaConsulta(response.getStatusCode().is5xxServerError(),motivoStatus(status));}}
                return response;
            }).build();
        contrato=HttpServiceProxyFactory.builderFor(RestClientAdapter.create(resource)).build().createClient(ValidacaoSessao.class);
    }
    public boolean validar(ValidacaoSessao.Entrada entrada) {
        long start=System.nanoTime();
        try {
            if(entrada==null || entrada.pessoaId()==null || entrada.sid()==null || entrada.jti()==null || !Set.of("GERENTE","COLABORADOR").contains(entrada.papel())) {throw new IdentidadeIndisponivelException();}
            var response=contrato.validar(entrada);
            if(response==null || response.valida()==null){throw new IdentidadeIndisponivelException(IdentidadeIndisponivelException.Motivo.CONTRATO);}
            metrics.counter("portal.identidade.chamadas","resultado",response.valida()?"valida":"invalida").increment();return response.valida();
        } catch(RuntimeException failure) {
            metrics.counter("portal.identidade.chamadas","resultado","indisponivel").increment();
            if(failure instanceof IdentidadeIndisponivelException unavailable){throw unavailable;}
            if(failure instanceof ResourceAccessException){throw new FalhaConsulta(true,timeout(failure)?IdentidadeIndisponivelException.Motivo.TIMEOUT:IdentidadeIndisponivelException.Motivo.COMUNICACAO);}
            throw new IdentidadeIndisponivelException(IdentidadeIndisponivelException.Motivo.CONTRATO);
        } finally {metrics.timer("portal.identidade.duracao").record(System.nanoTime()-start,TimeUnit.NANOSECONDS);}
    }
    private String token() {
        boolean locked=false;
        try {
            locked=emissao.tryLock(config.esperaToken().toMillis(),TimeUnit.MILLISECONDS);
            if(!locked){throw new IdentidadeIndisponivelException(IdentidadeIndisponivelException.Motivo.TOKEN_SERVICO);}
            var previous=storage.loadAuthorizedClient(REGISTRATION,config.clientId());
            var client=manager.authorize(OAuth2AuthorizeRequest.withClientRegistrationId(REGISTRATION).principal(config.clientId()).build());
            if(client==null || client.getAccessToken()==null){throw new IdentidadeIndisponivelException();}if(previous==null || !previous.getAccessToken().getTokenValue().equals(client.getAccessToken().getTokenValue())){metrics.counter("portal.identidade.tokens","resultado","emitido").increment();}
            return client.getAccessToken().getTokenValue();
        } catch(InterruptedException interrupted){Thread.currentThread().interrupt();throw new IdentidadeIndisponivelException();}
        catch(RuntimeException failure){metrics.counter("portal.identidade.tokens","resultado","falha").increment();
            boolean credencial=credencialRejeitada(failure);
            throw new IdentidadeIndisponivelException(credencial?IdentidadeIndisponivelException.Motivo.CREDENCIAL_SERVICO:IdentidadeIndisponivelException.Motivo.TOKEN_SERVICO);}
        finally {if(locked){emissao.unlock();}}
    }
    private static IdentidadeIndisponivelException.Motivo motivoStatus(int status){
        if(status==401 || status==403){return IdentidadeIndisponivelException.Motivo.CREDENCIAL_SERVICO;}
        return status>=500?IdentidadeIndisponivelException.Motivo.INTEGRACAO:IdentidadeIndisponivelException.Motivo.CONTRATO;
    }
    private static boolean credencialRejeitada(Throwable failure){
        for(Throwable cause=failure;cause!=null;cause=cause.getCause()){
            if(cause instanceof OAuth2AuthorizationException oauth && Set.of("invalid_client","unauthorized_client").contains(oauth.getError().getErrorCode())){return true;}
            if(cause instanceof RestClientResponseException response && (response.getStatusCode().value()==401 || response.getStatusCode().value()==403)){return true;}
        }
        return false;
    }
    private static boolean timeout(Throwable failure){
        for(Throwable cause=failure;cause!=null;cause=cause.getCause()){if(cause instanceof java.net.http.HttpTimeoutException || cause instanceof java.net.SocketTimeoutException){return true;}}return false;
    }
    private void invalidar(){storage.removeAuthorizedClient(REGISTRATION,config.clientId());}
    private static OAuth2AuthorizationException oauthInvalid(){return new OAuth2AuthorizationException(new OAuth2Error("invalid_token_response"));}
    @Override public void close(){transporte.close();}
    static final class FalhaConsulta extends IdentidadeIndisponivelException {
        final boolean transitoria;
        FalhaConsulta(boolean transitoria){this(transitoria,IdentidadeIndisponivelException.Motivo.INTEGRACAO);}
        FalhaConsulta(boolean transitoria,IdentidadeIndisponivelException.Motivo motivo){super(motivo);this.transitoria=transitoria;}
    }
}
