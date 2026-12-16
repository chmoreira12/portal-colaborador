package br.com.portalcolaborador.colaborador.jwt;
import java.time.*;
import java.util.*;
import java.util.concurrent.*;
import org.junit.jupiter.api.*;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.system.*;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.context.annotation.Import;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.test.context.*;
import org.springframework.test.web.servlet.MockMvc;
import org.testcontainers.junit.jupiter.*;
import org.testcontainers.postgresql.PostgreSQLContainer;
import com.github.tomakehurst.wiremock.WireMockServer;
import static com.github.tomakehurst.wiremock.core.WireMockConfiguration.options;
import static com.github.tomakehurst.wiremock.client.WireMock.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;
import static org.assertj.core.api.Assertions.*;
@SpringBootTest @ActiveProfiles("test") @Testcontainers @ExtendWith(OutputCaptureExtension.class)
@org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc(print=org.springframework.boot.webmvc.test.autoconfigure.MockMvcPrint.NONE)
@Import(SegurancaUsuarioHttpIT.EndpointTeste.class)
class SegurancaUsuarioHttpIT {
 @Container @ServiceConnection static final PostgreSQLContainer postgres=new PostgreSQLContainer("postgres:18.7").withDatabaseName("http_user").withUsername("teste").withPassword(UUID.randomUUID().toString());
 private static final WireMockServer server=new WireMockServer(options().dynamicPort());private static final String secret=UUID.randomUUID().toString();
 static{try{JwtUsuarioTest.keys();server.start();}catch(Exception e){throw new IllegalStateException("FIXTURE_CRIPTOGRAFICA",e);}}
 @DynamicPropertySource static void config(DynamicPropertyRegistry p){
  p.add("portal.identidade.base-url",server::baseUrl);p.add("portal.identidade.token-url",()->server.baseUrl()+"/oauth2/token");p.add("portal.identidade.secret",()->secret);
  p.add("portal.jwt-usuario.jwks-uri",()->server.baseUrl()+"/oauth2/jwks");
  p.add("portal.identidade.conexao",()->"300ms");p.add("portal.identidade.resposta",()->"500ms");p.add("portal.identidade.orcamento",()->"2s");
 }
 @Autowired MockMvc mvc;@Autowired org.springframework.security.web.FilterChainProxy filters;private String token;private String jti;
 @Autowired br.com.portalcolaborador.colaborador.identidade.ValidadorSessaoInterna consulta;
 @BeforeEach void setup()throws Exception{
  br.com.portalcolaborador.colaborador.identidade.CircuitoHttpTeste.reiniciar(consulta);
  server.resetRequests();server.stubFor(get("/oauth2/jwks").willReturn(okJson(new com.nimbusds.jose.jwk.JWKSet(JwtUsuarioTest.key.toPublicJWK()).toString())));
  server.stubFor(post("/oauth2/token").withBasicAuth("colaborador-service",secret).withHeader("X-Portal-Service-Request",equalTo("1")).willReturn(okJson("{\"access_token\":\"service-sintetico\",\"token_type\":\"Bearer\",\"expires_in\":300,\"scope\":\"sessoes:validar\"}")));
  answer("{\"valida\":true}",200,0);token=signed(c->{});jti=com.nimbusds.jwt.SignedJWT.parse(token).getJWTClaimsSet().getJWTID();
 }
 private String signed(java.util.function.Consumer<com.nimbusds.jwt.JWTClaimsSet.Builder> change)throws Exception{
  var now=Instant.now();var claims=JwtUsuarioTest.claims().issueTime(Date.from(now)).expirationTime(Date.from(now.plusSeconds(300)));change.accept(claims);return JwtUsuarioTest.sign(claims,JwtUsuarioTest.key,"k1",com.nimbusds.jose.JWSAlgorithm.RS256);
 }
 private void answer(String body,int status,int delay){server.stubFor(post("/internal/v1/sessoes/validacao").withHeader("Authorization",equalTo("Bearer service-sintetico")).willReturn(aResponse().withStatus(status).withHeader("Content-Type","application/json").withBody(body).withFixedDelay(delay)));}
 @AfterEach void privacy(CapturedOutput logs){assertThat(SecurityContextHolder.getContext().getAuthentication()).isNull();assertThat(logs.getAll().contains(token)).isFalse();assertThat(logs.getAll().contains(secret)).isFalse();assertThat(logs.getAll().contains("service-sintetico")).isFalse();}
 @AfterAll static void close(){server.stop();}
 @org.springframework.test.context.bean.override.convention.TestBean(name="permissoesUsuario",methodName="politicaTeste",enforceOverride=true)
 org.springframework.security.authorization.AuthorizationManager<org.springframework.security.web.access.intercept.RequestAuthorizationContext> permissoes;
 static org.springframework.security.authorization.AuthorizationManager<org.springframework.security.web.access.intercept.RequestAuthorizationContext> politicaTeste(){return (authentication,context)->new org.springframework.security.authorization.AuthorizationDecision(context.getRequest().getRequestURI().equals("/api/v1/_teste/contexto"));}
 @org.springframework.boot.test.context.TestComponent
 @org.springframework.web.bind.annotation.RestController
 static class EndpointTeste{
  @org.springframework.web.bind.annotation.RequestMapping("/api/v1/_teste/contexto") Map<String,Object> contexto(org.springframework.security.core.Authentication auth,jakarta.servlet.http.HttpServletRequest req){
   var jwt=((org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken)auth).getToken();
   return Map.of("pessoaId",auth.getName(),"sid",jwt.getClaimAsString("sid"),"roles",auth.getAuthorities().stream().map(org.springframework.security.core.GrantedAuthority::getAuthority).toList(),"sessaoHttp",req.getSession(false)!=null);
  }
 }
 private org.springframework.test.web.servlet.ResultActions request(String method,String path,String token)throws Exception{
  var req=org.springframework.test.web.servlet.request.MockMvcRequestBuilders.request(org.springframework.http.HttpMethod.valueOf(method),path);if(token!=null){req.header("Authorization","Bearer "+token);}return mvc.perform(req);
 }
 private void problem(org.springframework.test.web.servlet.ResultActions result,int status,String code)throws Exception{
  var response=result.andExpect(status().is(status)).andExpect(content().contentTypeCompatibleWith("application/problem+json")).andExpect(header().string("Cache-Control","no-store")).andExpect(jsonPath("$.status").value(status)).andExpect(jsonPath("$.codigo").value(code)).andExpect(jsonPath("$.type").value("about:blank")).andExpect(jsonPath("$.instance").exists()).andReturn().getResponse();
  if(status==401){assertThat(response.getHeader("WWW-Authenticate")).isEqualTo("Bearer");}else{assertThat(response.getHeader("WWW-Authenticate")).isNull();}
  assertThat(response.getHeader("Set-Cookie")).isNull();assertThat(response.getContentAsString().contains(token)).isFalse();
 }

 @Test void shouldAuthenticatePostWithNativeBearerAndNeverTrustHeadersOrCachePositiveResults()throws Exception{
  for(int i=0;i<2;i++){mvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post("/api/v1/_teste/contexto").header("Authorization","Bearer "+token).header("X-Pessoa-Id",UUID.randomUUID()).header("X-Papel","ADMIN")).andExpect(status().isOk()).andExpect(jsonPath("$.pessoaId").value(JwtUsuarioTest.PERSON)).andExpect(jsonPath("$.roles").value(org.hamcrest.Matchers.hasItem("ROLE_GERENTE"))).andExpect(jsonPath("$.sessaoHttp").value(false)).andExpect(header().doesNotExist("Set-Cookie"));}
  server.verify(2,postRequestedFor(urlEqualTo("/internal/v1/sessoes/validacao")).withRequestBody(matchingJsonPath("$.pessoaId",equalTo(JwtUsuarioTest.PERSON))).withRequestBody(matchingJsonPath("$.sid",equalTo(JwtUsuarioTest.SID))).withRequestBody(matchingJsonPath("$.jti",equalTo(jti))).withRequestBody(matchingJsonPath("$.papel",equalTo("GERENTE"))));
  assertThat(server.countRequestsMatching(postRequestedFor(urlEqualTo("/oauth2/token")).build()).getCount()).isLessThanOrEqualTo(1);
  server.verify(0,postRequestedFor(urlEqualTo("/internal/v1/sessoes/validacao")).withHeader("Authorization",equalTo("Bearer "+token)));
  answer("{\"valida\":false}",200,0);problem(request("GET","/api/v1/_teste/contexto",token),401,"AUTENTICACAO_INVALIDA");server.verify(3,postRequestedFor(urlEqualTo("/internal/v1/sessoes/validacao")));
 }
 @Test void shouldRejectMissingAlternativeAndAmbiguousCredentialsWithoutHttpSession()throws Exception{
  problem(request("POST","/api/v1/_teste/contexto",null),401,"AUTENTICACAO_INVALIDA");
  for(String h:List.of("Basic dGVzdGU6dGVzdGU=","Bearer ???","Bearer")){problem(mvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get("/api/v1/_teste/contexto").header("Authorization",h)),401,"AUTENTICACAO_INVALIDA");}
  problem(mvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post("/api/v1/_teste/contexto").cookie(new jakarta.servlet.http.Cookie("access_token",token)).param("access_token",token)),401,"AUTENTICACAO_INVALIDA");
  problem(mvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get("/api/v1/_teste/contexto").param("access_token",token)),401,"AUTENTICACAO_INVALIDA");
  problem(mvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get("/api/v1/_teste/contexto").header("Authorization","Bearer "+token,"Bearer invalid")),401,"AUTENTICACAO_INVALIDA");server.verify(0,postRequestedFor(urlEqualTo("/internal/v1/sessoes/validacao")));
 }
 @Test void shouldRejectCryptographicallyInvalidExpiredServiceAndWrongAudienceWithoutSessionQuery()throws Exception{
  String[] parts=token.split("\\.");String invalid=parts[0]+"."+parts[1]+"."+(parts[2].charAt(0)=='A'?"B":"A")+parts[2].substring(1);
  for(String value:List.of(invalid,signed(c->c.issueTime(Date.from(Instant.now().minusSeconds(600))).expirationTime(Date.from(Instant.now().minusSeconds(300)))),signed(c->c.audience("audiencia-invalida")),signed(c->c.claim("token_use","service")))){problem(request("GET","/api/v1/_teste/contexto",value),401,"AUTENTICACAO_INVALIDA");}server.verify(0,postRequestedFor(urlEqualTo("/internal/v1/sessoes/validacao")));
 }
 @Test void shouldMapInternalCredentialContractTimeoutAndServiceFailureTo503()throws Exception{
  for(int code:List.of(401,403,200)){answer("{}",code,0);problem(request("GET","/api/v1/_teste/contexto",token),503,"SERVICO_INDISPONIVEL");}
  answer("{}",200,900);problem(request("GET","/api/v1/_teste/contexto",token),503,"SERVICO_INDISPONIVEL");
 }
 @Test void shouldDenyUnknownBusinessDocsActuatorAndPublicAuthWithoutPublishingControllers()throws Exception{
  for(String p:List.of("/api/v1/setores","/api/v1/colaboradores","/api/v1/gerentes","/api/v1/pessoas/me","/logout","/login","/oauth2/token","/internal/v1/sessoes/validacao","/actuator/env","/v3/api-docs","/unknown")){problem(request("POST",p,token),403,"ACESSO_NEGADO");}
  problem(request("GET","/.well-known/oauth-protected-resource",token),401,"AUTENTICACAO_INVALIDA");
  assertThat(filters.getFilterChains()).hasSize(3);var user=filters.getFilterChains().getLast().getFilters();assertThat(user.stream().filter(f->f instanceof org.springframework.security.web.csrf.CsrfFilter).count()).isEqualTo(1);assertThat(user.stream().filter(f->f instanceof org.springframework.security.oauth2.server.resource.web.authentication.BearerTokenAuthenticationFilter).count()).isEqualTo(1);assertThat(user).noneMatch(f->f instanceof org.springframework.security.web.authentication.www.BasicAuthenticationFilter || f instanceof org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter);
  for(String p:List.of("/actuator/health","/actuator/health/liveness","/actuator/health/readiness")){mvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get(p)).andExpect(status().isOk());}
 }
 @Test void shouldIsolateConcurrentIdentitiesAndClearContextBetweenRequests()throws Exception{
  String other=UUID.randomUUID().toString(),otherToken=signed(c->c.subject(other));var begin=new CountDownLatch(1);
  try(var threads=Executors.newFixedThreadPool(2)){
   var first=threads.submit(()->{if(!begin.await(2,TimeUnit.SECONDS)){throw new IllegalStateException("PRAZO_TESTE");}return request("GET","/api/v1/_teste/contexto",token).andExpect(status().isOk()).andExpect(jsonPath("$.pessoaId").value(JwtUsuarioTest.PERSON)).andReturn().getRequest().getSession(false);});
   var second=threads.submit(()->{if(!begin.await(2,TimeUnit.SECONDS)){throw new IllegalStateException("PRAZO_TESTE");}return request("GET","/api/v1/_teste/contexto",otherToken).andExpect(status().isOk()).andExpect(jsonPath("$.pessoaId").value(other)).andReturn().getRequest().getSession(false);});
   begin.countDown();assertThat(first.get(5,TimeUnit.SECONDS)).isNull();assertThat(second.get(5,TimeUnit.SECONDS)).isNull();
  }
  problem(request("GET","/api/v1/_teste/contexto",null),401,"AUTENTICACAO_INVALIDA");
 }
 @Test void shouldReportTokenAcquisitionFailureAs503WithoutCallingSession()throws Exception{
  answer("{}",401,0);problem(request("GET","/api/v1/_teste/contexto",token),503,"SERVICO_INDISPONIVEL");
  server.resetRequests();server.stubFor(post("/oauth2/token").willReturn(aResponse().withStatus(401).withHeader("Content-Type","application/json").withBody("{\"error\":\"invalid_client\"}")));
  problem(request("GET","/api/v1/_teste/contexto",token),503,"SERVICO_INDISPONIVEL");server.verify(1,postRequestedFor(urlEqualTo("/oauth2/token")));server.verify(0,postRequestedFor(urlEqualTo("/internal/v1/sessoes/validacao")));
 }
 @Test void shouldReturn503WithoutRemoteCallWhenActualCircuitIsOpen()throws Exception{
  answer("{}",503,0);for(int i=0;i<3;i++){problem(request("GET","/api/v1/_teste/contexto",token),503,"SERVICO_INDISPONIVEL");}
  assertThat(br.com.portalcolaborador.colaborador.identidade.CircuitoHttpTeste.aberto(consulta)).isTrue();server.resetRequests();
  problem(request("GET","/api/v1/_teste/contexto",token),503,"SERVICO_INDISPONIVEL");server.verify(0,postRequestedFor(urlEqualTo("/internal/v1/sessoes/validacao")));
 }

}
