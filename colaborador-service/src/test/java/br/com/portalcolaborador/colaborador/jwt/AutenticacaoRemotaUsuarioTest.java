package br.com.portalcolaborador.colaborador.jwt;
import br.com.portalcolaborador.security.common.VerificacaoUsuarioIndisponivelException;
import br.com.portalcolaborador.security.common.SessaoUsuarioInvalidaException;
import br.com.portalcolaborador.security.common.AutenticacaoJwtUsuario;
import java.net.URI;
import java.time.*;
import java.util.*;
import java.util.concurrent.*;
import org.junit.jupiter.api.*;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.boot.test.system.*;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.server.resource.InvalidBearerTokenException;
import org.springframework.security.oauth2.server.resource.authentication.BearerTokenAuthenticationToken;
import br.com.portalcolaborador.colaborador.identidade.*;
import com.github.tomakehurst.wiremock.WireMockServer;
import com.github.tomakehurst.wiremock.extension.*;
import com.github.tomakehurst.wiremock.stubbing.ServeEvent;
import static com.github.tomakehurst.wiremock.core.WireMockConfiguration.options;
import static com.github.tomakehurst.wiremock.client.WireMock.*;
import static org.assertj.core.api.Assertions.*;
@ExtendWith(OutputCaptureExtension.class)
class AutenticacaoRemotaUsuarioTest {
 private WireMockServer server;private io.micrometer.core.instrument.simple.SimpleMeterRegistry metrics;private ClienteIdentidade client;private ValidadorSessaoInterna resilient;private DecoderUsuarioRemoto decoder;private AutenticacaoJwtUsuario auth;
 private String secret,token,jti;private final CountDownLatch arrived=new CountDownLatch(1),release=new CountDownLatch(1);private volatile boolean block;
 @BeforeAll static void keys()throws Exception{JwtUsuarioTest.keys();}
 @BeforeEach void setup()throws Exception{
 server=new WireMockServer(options().dynamicPort().extensions(new ServeEventListener(){public String getName(){return "barreira-consulta";}@Override public void afterMatch(ServeEvent event,Parameters params){if(block && event.getRequest().getUrl().equals("/internal/v1/sessoes/validacao")){arrived.countDown();try{if(!release.await(2,TimeUnit.SECONDS)){throw new IllegalStateException("PRAZO_TESTE");}}catch(InterruptedException e){Thread.currentThread().interrupt();throw new IllegalStateException("INTERROMPIDO_TESTE");}}}}));server.start();metrics=new io.micrometer.core.instrument.simple.SimpleMeterRegistry();secret=UUID.randomUUID().toString();
 server.stubFor(get("/oauth2/jwks").willReturn(okJson(new com.nimbusds.jose.jwk.JWKSet(JwtUsuarioTest.key.toPublicJWK()).toString())));
 server.stubFor(post("/oauth2/token").withHeader("X-Portal-Service-Request",equalTo("1")).withBasicAuth("colaborador-service",secret).withRequestBody(containing("grant_type=client_credentials")).willReturn(okJson("{\"access_token\":\"service-sintetico\",\"token_type\":\"Bearer\",\"expires_in\":300,\"scope\":\"sessoes:validar\"}")));
 answer("{\"valida\":true}",200,0);var claims=JwtUsuarioTest.claims();token=JwtUsuarioTest.sign(claims,JwtUsuarioTest.key,"k1",com.nimbusds.jose.JWSAlgorithm.RS256);jti=com.nimbusds.jwt.SignedJWT.parse(token).getJWTClaimsSet().getJWTID();
 create(8,100,Duration.ofMillis(700));
 }
 private IdentidadeProperties config(Duration read){var base=URI.create(server.baseUrl());return new IdentidadeProperties(base,base.resolve("/oauth2/token"),"colaborador-service",secret,true,Duration.ofMillis(300),read,Duration.ofSeconds(2),Duration.ofSeconds(3),Duration.ofMillis(500),Duration.ofSeconds(30),"sessoes:validar");}
 private void create(int capacity,int minimum,Duration read){var config=config(read);decoder=new DecoderUsuarioRemoto(new JwtUsuarioProperties("https://identity.example.com","portal-api",URI.create(server.baseUrl()+"/oauth2/jwks"),Duration.ofMinutes(5),Set.of()),config,JwtUsuarioTest.CLOCK);client=new ClienteIdentidade(config,Clock.systemUTC(),metrics);resilient=new ValidadorSessaoInterna(client,config,new ResilienciaIdentidadeProperties(capacity,Duration.ofMillis(10),minimum,minimum,100,Duration.ofSeconds(30),1,2,Duration.ofMillis(10)),metrics);var verification=new VerificacaoSessaoUsuario(resilient);auth=new AutenticacaoJwtUsuario(decoder,verification::verificar);}
 private void answer(String body,int status,int delay){server.stubFor(post("/internal/v1/sessoes/validacao").withHeader("Authorization",equalTo("Bearer service-sintetico")).willReturn(aResponse().withStatus(status).withHeader("Content-Type","application/json").withBody(body).withFixedDelay(delay)));}
 private org.springframework.security.core.Authentication authenticate(){var request=new BearerTokenAuthenticationToken(token);request.setDetails(Map.of("pessoaId",UUID.randomUUID(),"papel","ADMIN"));return auth.authenticate(request);}
 private void resources(){resilient.close();client.close();decoder.close();}
 @AfterEach void close(CapturedOutput logs){release.countDown();try{resources();assertThat(SecurityContextHolder.getContext().getAuthentication()).isNull();assertThat(logs.getAll().contains(token)).isFalse();assertThat(logs.getAll().contains(secret)).isFalse();assertThat(logs.getAll().contains("service-sintetico")).isFalse();}finally{server.stop();metrics.close();SecurityContextHolder.clearContext();}}
 private void unavailable(VerificacaoUsuarioIndisponivelException.Motivo expected){var failure=catchThrowable(this::authenticate);assertThat(failure).isInstanceOf(VerificacaoUsuarioIndisponivelException.class).hasNoCause();assertThat(((VerificacaoUsuarioIndisponivelException)failure).motivo()).isEqualTo(expected);}
 @Test void shouldOnlyForwardVerifiedClaimsReuseServiceTokenAndRecheckAfterNegativeResponse(){
 assertThat(authenticate().getName()).isEqualTo(JwtUsuarioTest.PERSON);assertThat(authenticate().getAuthorities()).extracting("authority").contains("ROLE_GERENTE").doesNotContain("ROLE_ADMIN","SCOPE_sessoes:validar");
 server.verify(2,postRequestedFor(urlEqualTo("/internal/v1/sessoes/validacao")).withRequestBody(matchingJsonPath("$.pessoaId",equalTo(JwtUsuarioTest.PERSON))).withRequestBody(matchingJsonPath("$.sid",equalTo(JwtUsuarioTest.SID))).withRequestBody(matchingJsonPath("$.papel",equalTo("GERENTE"))).withRequestBody(matchingJsonPath("$.jti",equalTo(jti))));server.verify(1,postRequestedFor(urlEqualTo("/oauth2/token")));server.verify(0,postRequestedFor(urlEqualTo("/internal/v1/sessoes/validacao")).withHeader("Authorization",equalTo("Bearer "+token)));
 answer("{\"valida\":false}",200,0);assertThatThrownBy(this::authenticate).isInstanceOf(SessaoUsuarioInvalidaException.class);server.verify(3,postRequestedFor(urlEqualTo("/internal/v1/sessoes/validacao")));server.verify(1,postRequestedFor(urlEqualTo("/oauth2/token")));
 }
 @Test void shouldNeverQuerySessionOrAcquireOAuthTokenForInvalidJwt()throws Exception{
 var cases=List.of("invalid",JwtUsuarioTest.sign(JwtUsuarioTest.claims().issueTime(Date.from(JwtUsuarioTest.NOW.minusSeconds(400))).expirationTime(Date.from(JwtUsuarioTest.NOW.minusSeconds(100))),JwtUsuarioTest.key,"k1",com.nimbusds.jose.JWSAlgorithm.RS256),JwtUsuarioTest.sign(JwtUsuarioTest.claims().claim("token_use","service"),JwtUsuarioTest.key,"k1",com.nimbusds.jose.JWSAlgorithm.RS256));
 for(var value:cases){assertThatThrownBy(()->auth.authenticate(new BearerTokenAuthenticationToken(value))).isInstanceOf(InvalidBearerTokenException.class);}server.verify(0,postRequestedFor(urlEqualTo("/oauth2/token")));server.verify(0,postRequestedFor(urlEqualTo("/internal/v1/sessoes/validacao")));
 }
 @Test void shouldPreserveInternalCredentialAndContractFailuresWithoutRetry(){
 for(int status:List.of(401,403,200)){server.resetRequests();answer("{}",status,0);unavailable(status==200?VerificacaoUsuarioIndisponivelException.Motivo.CONTRATO:VerificacaoUsuarioIndisponivelException.Motivo.CREDENCIAL_SERVICO);server.verify(1,postRequestedFor(urlEqualTo("/internal/v1/sessoes/validacao")));}
 }
 @Test void shouldFailClosedForTimeoutTokenFailureAndMissingCryptographicMaterial(){
 answer("{}",200,1100);unavailable(VerificacaoUsuarioIndisponivelException.Motivo.TIMEOUT);server.resetRequests();answer("{\"valida\":true}",200,0);
 resources();create(8,100,Duration.ofMillis(700));server.stubFor(post("/oauth2/token").willReturn(aResponse().withStatus(401).withHeader("Content-Type","application/json").withBody("{\"error\":\"invalid_client\"}")));unavailable(VerificacaoUsuarioIndisponivelException.Motivo.CREDENCIAL_SERVICO);server.verify(0,postRequestedFor(urlEqualTo("/internal/v1/sessoes/validacao")));
 resources();create(8,100,Duration.ofMillis(700));server.stubFor(get("/oauth2/jwks").willReturn(aResponse().withStatus(503)));unavailable(VerificacaoUsuarioIndisponivelException.Motivo.MATERIAL_CRIPTOGRAFICO);
 }
 @Test void shouldPreserveOpenCircuitWithoutAnotherRemoteCall(){resources();create(2,2,Duration.ofMillis(700));answer("{}",503,0);unavailable(VerificacaoUsuarioIndisponivelException.Motivo.INTEGRACAO);server.resetRequests();unavailable(VerificacaoUsuarioIndisponivelException.Motivo.CIRCUITO_ABERTO);server.verify(0,postRequestedFor(urlEqualTo("/internal/v1/sessoes/validacao")));}
 @Test void shouldPreserveBulkheadSaturationWithoutAuthentication()throws Exception{
 resources();create(1,100,Duration.ofMillis(1500));block=true;
 try(var executor=Executors.newSingleThreadExecutor()){
 var first=executor.submit(this::authenticate);try{assertThat(arrived.await(2,TimeUnit.SECONDS)).isTrue();unavailable(VerificacaoUsuarioIndisponivelException.Motivo.SATURACAO);}finally{release.countDown();}assertThat(first.get(2,TimeUnit.SECONDS).isAuthenticated()).isTrue();server.verify(1,postRequestedFor(urlEqualTo("/internal/v1/sessoes/validacao")));
 }}
}
