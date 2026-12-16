package br.com.portalcolaborador.identidade.jwt;
import br.com.portalcolaborador.security.common.SessaoUsuarioInvalidaException;
import br.com.portalcolaborador.security.common.AutenticacaoJwtUsuario;
import java.time.*;
import org.springframework.security.oauth2.jwt.*;
import java.util.*;
import java.util.concurrent.*;
import org.junit.jupiter.api.*;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.system.*;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.server.resource.InvalidBearerTokenException;
import org.springframework.security.oauth2.server.resource.authentication.BearerTokenAuthenticationToken;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;
import org.testcontainers.junit.jupiter.*;
import org.testcontainers.postgresql.PostgreSQLContainer;
import br.com.portalcolaborador.identidade.conta.*;
import br.com.portalcolaborador.identidade.convite.Senhas;
import br.com.portalcolaborador.identidade.sessao.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;
import static org.assertj.core.api.Assertions.*;
@org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc(print=org.springframework.boot.webmvc.test.autoconfigure.MockMvcPrint.NONE)
@SpringBootTest @ActiveProfiles("test") @Import({ConfiguracaoTesteSessoes.class,SegurancaUsuarioHttpIT.EndpointTeste.class}) @Testcontainers @ExtendWith(OutputCaptureExtension.class)
class SegurancaUsuarioHttpIT {
 @Container @ServiceConnection static final PostgreSQLContainer postgres=new PostgreSQLContainer("postgres:18.7").withDatabaseName("auth_sessao").withUsername("teste").withPassword(UUID.randomUUID().toString());
 @Autowired AutenticacaoJwtUsuario auth;@Autowired FluxoSessoes sessoes;@Autowired ProtecaoPessoa protecao;@Autowired ContaRepository contas;@Autowired Senhas senhas;
 @Autowired JdbcTemplate jdbc;@Autowired PlatformTransactionManager transactions;@Autowired ConfiguracaoTesteSessoes.RelogioTeste clock;@Autowired EmissorAccessToken emissor;
 private UUID pessoa,conta;private EmissaoSessao session;private String email,hash;private final List<String> secrets=new ArrayList<>();
 @BeforeEach void setup(){clock.definir(Instant.parse("2026-12-14T12:00:00Z"));pessoa=UUID.randomUUID();email=pessoa+"@empresa.example.com";char[] senha=" Uma frase segura de autenticação 94! ".toCharArray();try{hash=senhas.codificar(senha);conta=new TransactionTemplate(transactions).execute(status->{protecao.bloquear(pessoa);var c=contas.saveAndFlush(new Conta(pessoa,email,Papel.GERENTE,SituacaoCadastral.ATIVO,1));jdbc.update("INSERT INTO credenciais(conta_id,senha_hash,criada_em) VALUES (?,?,?)",c.getId(),hash,java.sql.Timestamp.from(clock.instant()));jdbc.update("UPDATE contas SET estado_ativacao='ATIVA' WHERE id=?",c.getId());return c.getId();});session=sessoes.autenticar(email,senha);secrets.add(session.accessToken());secrets.add(session.refreshToken());}finally{Arrays.fill(senha,'\0');}}
 @AfterEach void cleanup(CapturedOutput logs){try{assertThat(logs.getAll().contains(email)).isFalse();assertThat(logs.getAll().contains(hash)).isFalse();for(String value:secrets){assertThat(logs.getAll().contains(value)).isFalse();}assertThat(SecurityContextHolder.getContext().getAuthentication()).isNull();}finally{jdbc.update("DELETE FROM auditoria_sessoes");jdbc.update("DELETE FROM refresh_tokens");jdbc.update("DELETE FROM sessoes");jdbc.update("DELETE FROM quarentenas_pessoa");jdbc.update("DELETE FROM contas");jdbc.update("DELETE FROM restricoes_pessoa");jdbc.update("DELETE FROM protecoes_pessoa");SecurityContextHolder.clearContext();}}
 private org.springframework.security.core.Authentication authenticate(String token){return auth.authenticate(new BearerTokenAuthenticationToken(token));}
 private String signed(UUID p,UUID sid,Papel papel){var t=emissor.emitir(p,sid,papel,clock.instant().plusSeconds(3600),clock.instant().plusSeconds(86400));secrets.add(t.valor());return t.valor();}
 private void denied(String token){assertThatThrownBy(()->authenticate(token)).isInstanceOf(SessaoUsuarioInvalidaException.class).hasNoCause();}

 @Autowired org.springframework.test.web.servlet.MockMvc mvc;@Autowired org.springframework.security.web.FilterChainProxy filters;
 @Autowired org.springframework.security.oauth2.jwt.JwtEncoder encoder;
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
  assertThat(response.getHeader("Set-Cookie")).isNull();assertThat(response.getContentAsString().contains(session.accessToken())).isFalse();
 }
 @Test void shouldAuthenticateNativeBearerBeforeControllerAndPreserveCsrfForPost()throws Exception{
  for(String method:List.of("GET","POST")){request(method,"/api/v1/_teste/contexto",session.accessToken()).andExpect(status().isOk()).andExpect(jsonPath("$.pessoaId").value(pessoa.toString())).andExpect(jsonPath("$.sid").value(session.sessaoId().toString())).andExpect(jsonPath("$.roles").value(org.hamcrest.Matchers.hasItem("ROLE_GERENTE"))).andExpect(jsonPath("$.sessaoHttp").value(false)).andExpect(header().doesNotExist("Set-Cookie"));}
  mvc.perform(get("/api/v1/_teste/contexto").header("Authorization","Bearer "+session.accessToken()).header("X-Pessoa-Id",UUID.randomUUID()).header("X-Papel","ADMIN")).andExpect(jsonPath("$.pessoaId").value(pessoa.toString()));
  assertThat(SecurityContextHolder.getContext().getAuthentication()).isNull();
 }
 @Test void shouldRejectMissingMalformedAlternativeAndAmbiguousCredentialsWithoutSession()throws Exception{
  for(String method:List.of("GET","POST")){problem(request(method,"/api/v1/_teste/contexto",null),401,"AUTENTICACAO_INVALIDA");}
  for(String header:List.of("Basic dGVzdGU6dGVzdGU=","Bearer ???","Bearer")){problem(mvc.perform(post("/api/v1/_teste/contexto").header("Authorization",header)),401,"AUTENTICACAO_INVALIDA");}
  problem(mvc.perform(post("/api/v1/_teste/contexto").cookie(new jakarta.servlet.http.Cookie("access_token",session.accessToken())).param("access_token",session.accessToken()).header("X-Authorization","Bearer "+session.accessToken())),401,"AUTENTICACAO_INVALIDA");
  problem(mvc.perform(get("/api/v1/_teste/contexto").param("access_token",session.accessToken())),401,"AUTENTICACAO_INVALIDA");
  problem(mvc.perform(get("/api/v1/_teste/contexto").header("Authorization","Bearer "+session.accessToken(),"Bearer invalid")),401,"AUTENTICACAO_INVALIDA");
  var previous=new org.springframework.mock.web.MockHttpSession();var context=SecurityContextHolder.createEmptyContext();context.setAuthentication(new org.springframework.security.authentication.UsernamePasswordAuthenticationToken("injetado",null,List.of(new org.springframework.security.core.authority.SimpleGrantedAuthority("ROLE_GERENTE"))));previous.setAttribute("SPRING_SECURITY_CONTEXT",context);
  problem(mvc.perform(get("/api/v1/_teste/contexto").session(previous)),401,"AUTENTICACAO_INVALIDA");
 }
 private String changed(java.util.function.Consumer<JwtClaimsSet.Builder> change)throws Exception{
  var parsed=com.nimbusds.jwt.SignedJWT.parse(session.accessToken());var claims=JwtClaimsSet.builder().claims(c->c.putAll(encoderClaims()));change.accept(claims);
  String value=encoder.encode(JwtEncoderParameters.from(JwsHeader.with(org.springframework.security.oauth2.jose.jws.SignatureAlgorithm.RS256).keyId(parsed.getHeader().getKeyID()).type("at+jwt").build(),claims.build())).getTokenValue();secrets.add(value);return value;
 }
 @Autowired @org.springframework.beans.factory.annotation.Qualifier("decoderUsuario") JwtDecoder decoder;
 private Map<String,Object> encoderClaims(){return decoder.decode(session.accessToken()).getClaims();}
 @Test void shouldRejectBadSignatureExpiredAudienceAndServiceProfilesBeforePersistence()throws Exception{
  String[] parts=session.accessToken().split("\\.");String invalid=parts[0]+"."+parts[1]+"."+(parts[2].charAt(0)=='A'?"B":"A")+parts[2].substring(1);
  var expired=changed(c->c.issuedAt(clock.instant().minusSeconds(600)).expiresAt(clock.instant().minusSeconds(300)));
  var audience=changed(c->c.audience(List.of("audiencia-invalida")));var service=changed(c->c.claim("token_use","service"));
  jdbc.execute("ALTER TABLE sessoes RENAME TO sessoes_offline");try{for(String token:List.of(invalid,expired,audience,service)){problem(request("POST","/api/v1/_teste/contexto",token),401,"AUTENTICACAO_INVALIDA");}}finally{jdbc.execute("ALTER TABLE sessoes_offline RENAME TO sessoes");}
 }
 @Test void shouldDistinguishInvalidSessionsAndUnavailablePersistence()throws Exception{
  for(String token:List.of(signed(pessoa,UUID.randomUUID(),Papel.GERENTE),signed(UUID.randomUUID(),session.sessaoId(),Papel.GERENTE),signed(pessoa,session.sessaoId(),Papel.COLABORADOR))){problem(request("GET","/api/v1/_teste/contexto",token),401,"AUTENTICACAO_INVALIDA");}
  jdbc.execute("ALTER TABLE sessoes RENAME TO sessoes_offline");try{problem(request("GET","/api/v1/_teste/contexto",session.accessToken()),503,"SERVICO_INDISPONIVEL");}finally{jdbc.execute("ALTER TABLE sessoes_offline RENAME TO sessoes");}
 }
 @Test void shouldRecheckSessionAfterCommittedRevocationAndNeverReuseContext()throws Exception{
  request("GET","/api/v1/_teste/contexto",session.accessToken()).andExpect(status().isOk());sessoes.revogar(conta,session.sessaoId(),MotivoRevogacao.LOGOUT);
  problem(request("GET","/api/v1/_teste/contexto",session.accessToken()),401,"AUTENTICACAO_INVALIDA");problem(request("GET","/api/v1/_teste/contexto",null),401,"AUTENTICACAO_INVALIDA");
 }
 @Test void shouldDenyBusinessUnknownOperationalAndFutureAuthRoutesDespiteValidAuthentication()throws Exception{
  for(String path:List.of("/api/v1/auth/logout","/api/v1/auth/ativacao","/api/v1/contas","/actuator/env","/v3/api-docs","/swagger-ui/index.html","/logout","/login","/oauth2/authorize","/unknown")){problem(request("POST",path,session.accessToken()),403,"ACESSO_NEGADO");}
  problem(request("GET","/.well-known/oauth-protected-resource",session.accessToken()),401,"AUTENTICACAO_INVALIDA");
  assertThat(filters.getFilterChains()).hasSize(5);var user=filters.getFilterChains().getLast().getFilters();assertThat(user.stream().filter(f->f instanceof org.springframework.security.web.csrf.CsrfFilter).count()).isEqualTo(1);assertThat(user.stream().filter(f->f instanceof org.springframework.security.oauth2.server.resource.web.authentication.BearerTokenAuthenticationFilter).count()).isEqualTo(1);
  assertThat(user).noneMatch(f->f instanceof org.springframework.security.web.authentication.www.BasicAuthenticationFilter || f instanceof org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter);
  mvc.perform(get("/oauth2/jwks")).andExpect(status().isOk()).andExpect(jsonPath("$.keys[0].d").doesNotExist());
  for(String p:List.of("/actuator/health","/actuator/health/liveness","/actuator/health/readiness")){mvc.perform(get(p)).andExpect(status().isOk());}
 }
 @Test void shouldIsolateConcurrentValidIdentitiesWithoutLeakingSecurityContext()throws Exception{
  UUID other=UUID.randomUUID();char[] password=" Outra frase segura de teste 83! ".toCharArray();
  String otherHash=senhas.codificar(password);String otherEmail=other+"@empresa.example.com";
  new TransactionTemplate(transactions).executeWithoutResult(status->{protecao.bloquear(other);var c=contas.saveAndFlush(new Conta(other,otherEmail,Papel.COLABORADOR,SituacaoCadastral.ATIVO,1));jdbc.update("INSERT INTO credenciais(conta_id,senha_hash,criada_em) VALUES (?,?,?)",c.getId(),otherHash,java.sql.Timestamp.from(clock.instant()));jdbc.update("UPDATE contas SET estado_ativacao='ATIVA' WHERE id=?",c.getId());});
  String otherToken;try{var result=sessoes.autenticar(otherEmail,password);otherToken=result.accessToken();secrets.add(otherToken);secrets.add(result.refreshToken());}finally{Arrays.fill(password,'\0');}
  var start=new CountDownLatch(1);try(var threads=Executors.newFixedThreadPool(2)){
   var first=threads.submit(()->{if(!start.await(2,TimeUnit.SECONDS)){throw new IllegalStateException("PRAZO_TESTE");}return request("GET","/api/v1/_teste/contexto",session.accessToken()).andExpect(status().isOk()).andExpect(jsonPath("$.pessoaId").value(pessoa.toString())).andReturn().getRequest().getSession(false);});
   var second=threads.submit(()->{if(!start.await(2,TimeUnit.SECONDS)){throw new IllegalStateException("PRAZO_TESTE");}return request("GET","/api/v1/_teste/contexto",otherToken).andExpect(status().isOk()).andExpect(jsonPath("$.pessoaId").value(other.toString())).andExpect(jsonPath("$.roles").value(org.hamcrest.Matchers.hasItem("ROLE_COLABORADOR"))).andReturn().getRequest().getSession(false);});
   start.countDown();assertThat(first.get(5,TimeUnit.SECONDS)).isNull();assertThat(second.get(5,TimeUnit.SECONDS)).isNull();
  }
 }

}
