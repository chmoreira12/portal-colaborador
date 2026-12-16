package br.com.portalcolaborador.identidade.oauth2;
import java.net.*;
import java.net.http.*;
import java.time.*;
import java.util.*;
import java.util.concurrent.*;
import org.junit.jupiter.api.*;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.system.*;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.oauth2.core.*;
import org.springframework.security.oauth2.jwt.*;
import org.springframework.security.oauth2.server.authorization.client.RegisteredClient;
import org.springframework.test.context.ActiveProfiles;
import org.testcontainers.junit.jupiter.*;
import org.testcontainers.postgresql.PostgreSQLContainer;
import static org.assertj.core.api.Assertions.*;
import static org.awaitility.Awaitility.await;
@SpringBootTest(webEnvironment=SpringBootTest.WebEnvironment.RANDOM_PORT) @ActiveProfiles("test") @Testcontainers @ExtendWith(OutputCaptureExtension.class)
class AuthorizationServerIT {
 @Container @ServiceConnection static final PostgreSQLContainer postgres=new PostgreSQLContainer("postgres:18.7").withDatabaseName("as_http").withUsername("teste").withPassword(UUID.randomUUID().toString());
 @Autowired org.springframework.security.web.FilterChainProxy filterProxy;@Autowired org.springframework.transaction.PlatformTransactionManager transactionManager;@LocalServerPort int port;@Autowired ClientesServico clients;@Autowired PasswordEncoder encoder;@Autowired JdbcTemplate jdbc;@Autowired @org.springframework.beans.factory.annotation.Qualifier("decoderServico") JwtDecoder decoder;@Autowired @org.springframework.beans.factory.annotation.Qualifier("decoderUsuario") JwtDecoder decoderUsuario;@Autowired JwtEncoder jwtEncoder;@Autowired br.com.portalcolaborador.identidade.jwt.EmissorAccessToken emissorUsuario;
 private HttpClient http;private String secret,hash;private RegisteredClient client;private final List<String> protectedValues=new ArrayList<>();
 @BeforeEach void setup(){http=HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(3)).followRedirects(HttpClient.Redirect.NEVER).build();secret=UUID.randomUUID().toString();hash=encoder.encode(secret);protectedValues.add(secret);protectedValues.add(hash);
 client=RegisteredClient.withId(UUID.randomUUID().toString()).clientId("colaborador-service").clientName("Sintético").clientSecret(hash).clientAuthenticationMethod(ClientAuthenticationMethod.CLIENT_SECRET_BASIC).authorizationGrantType(AuthorizationGrantType.CLIENT_CREDENTIALS).scope("sessoes:validar").build();clients.save(client);clients.definirHabilitado(UUID.fromString(client.getId()),true);}
 @AfterEach void cleanup(CapturedOutput output){try{for(var value:protectedValues){assertThat(output.getAll().contains(value)).isFalse();}}finally{http.close();jdbc.update("DELETE FROM oauth2_registered_client");}}
 private URI uri(String path){return URI.create("http://127.0.0.1:"+port+path);}
 private HttpResponse<String> token(String id,String value,String grant,String scope)throws Exception{
 var basic=Base64.getEncoder().encodeToString((id+":"+value).getBytes(java.nio.charset.StandardCharsets.UTF_8));
 return http.send(HttpRequest.newBuilder(uri("/oauth2/token")).timeout(Duration.ofSeconds(12)).header("Authorization","Basic "+basic).header("X-Portal-Service-Request","1").header("Content-Type","application/x-www-form-urlencoded").POST(HttpRequest.BodyPublishers.ofString("grant_type="+grant+"&scope="+URLEncoder.encode(scope,java.nio.charset.StandardCharsets.UTF_8))).build(),HttpResponse.BodyHandlers.ofString());}
 private Map<?,?> json(String s){return new tools.jackson.databind.json.JsonMapper().readValue(s,Map.class);}
 private String emitir()throws Exception{var response=token(client.getClientId(),secret,"client_credentials","sessoes:validar");assertThat(response.statusCode()).as("OAuth2 %s",json(response.body()).get("error")).isEqualTo(200);String value=(String)json(response.body()).get("access_token");protectedValues.add(value);return value;}
 @Test void shouldIssueNativeScopedRs256TokensAndOnlyPublishPublicJwks()throws Exception{
 var value=emitir();assertThatThrownBy(()->decoderUsuario.decode(value)).isInstanceOf(JwtException.class);var jwt=decoder.decode(value);assertThat(jwt.getSubject()).isEqualTo(client.getClientId());assertThat(jwt.getAudience()).containsExactly("portal-internal");assertThat(jwt.getIssuer().toString()).isEqualTo("https://identity.example.com");
 assertThat(jwt.getHeaders()).containsEntry("alg","RS256").containsEntry("kid","teste").containsEntry("typ","at+jwt");assertThat(jwt.getClaimAsString("token_use")).isEqualTo("service");assertThat(jwt.hasClaim("sid")).isFalse();assertThat(jwt.hasClaim("roles")).isFalse();assertThat(Duration.between(jwt.getIssuedAt(),jwt.getExpiresAt()).toSeconds()).isEqualTo(300);
 var response=token(client.getClientId(),secret,"client_credentials","sessoes:validar");protectedValues.add((String)json(response.body()).get("access_token"));assertThat(json(response.body()).containsKey("refresh_token")).isFalse();assertThat(response.headers().firstValue("Cache-Control").orElse("")).contains("no-store");assertThat(response.headers().allValues("Set-Cookie")).isEmpty();
 var keys=http.send(HttpRequest.newBuilder(uri("/oauth2/jwks")).GET().build(),HttpResponse.BodyHandlers.ofString());assertThat(keys.statusCode()).isEqualTo(200);
 var set=com.nimbusds.jose.jwk.JWKSet.parse(keys.body());assertThat(set.getKeys()).isNotEmpty();assertThat(set.getKeys().stream().noneMatch(com.nimbusds.jose.jwk.JWK::isPrivate)).isTrue();
 var independent=NimbusJwtDecoder.withJwkSource(new com.nimbusds.jose.jwk.source.ImmutableJWKSet<>(set)).build();independent.setJwtValidator(new JwtTypeValidator("at+jwt"));assertThat(independent.decode(value).getId()).isEqualTo(jwt.getId());
 assertThat(jdbc.queryForObject("SELECT count(*) FROM sessoes",Long.class)).isZero();}
 @Test void shouldRejectUserTokensAndSignedServiceTokensWithInvalidProfiles()throws Exception{
 var user=emissorUsuario.emitir(UUID.randomUUID(),UUID.randomUUID(),br.com.portalcolaborador.identidade.conta.Papel.GERENTE,Instant.now().plusSeconds(600),Instant.now().plusSeconds(3600));protectedValues.add(user.valor());assertThat(decoderUsuario.decode(user.valor()).getSubject()).isNotBlank();assertThatThrownBy(()->decoder.decode(user.valor())).isInstanceOf(JwtException.class);
 var current=decoder.decode(emitir());
 for(String variant:List.of("aud","type","roles","revision","lifetime")){
 var claims=JwtClaimsSet.builder().claims(c->c.putAll(current.getClaims()));var header=JwsHeader.with(org.springframework.security.oauth2.jose.jws.SignatureAlgorithm.RS256).keyId("teste").type("at+jwt");
 switch(variant){case "aud"->claims.audience(List.of("portal-api"));case "type"->header.type("JWT");case "roles"->claims.claim("roles",List.of("GERENTE"));case "revision"->claims.claim("client_rev",0);case "lifetime"->claims.expiresAt(current.getIssuedAt().plusSeconds(301));default->throw new IllegalStateException();}
 var bad=jwtEncoder.encode(JwtEncoderParameters.from(header.build(),claims.build())).getTokenValue();protectedValues.add(bad);assertThatThrownBy(()->decoder.decode(bad)).isInstanceOf(JwtException.class);
 }}
 @Test void shouldRejectInvalidClientsMethodsGrantsAndScopes()throws Exception{
 assertThat(token("inexistente",secret,"client_credentials","sessoes:validar").statusCode()).isEqualTo(401);
 assertThat(token(client.getClientId(),"errado","client_credentials","sessoes:validar").statusCode()).isEqualTo(401);
 for(String g:List.of("password","authorization_code","refresh_token")){assertThat(token(client.getClientId(),secret,g,"sessoes:validar").statusCode()).isEqualTo(400);}
 assertThat(token(client.getClientId(),secret,"client_credentials","identidade:sincronizar").statusCode()).isEqualTo(400);
 clients.definirHabilitado(UUID.fromString(client.getId()),false);assertThat(token(client.getClientId(),secret,"client_credentials","sessoes:validar").statusCode()).isEqualTo(401);}
 @Test void shouldInvalidateOnBlockRotationScopeChangeAndNeverRestoreOldTokens()throws Exception{
 var value=emitir();clients.definirHabilitado(UUID.fromString(client.getId()),false);assertThatThrownBy(()->decoder.decode(value)).isInstanceOf(JwtException.class);
 clients.definirHabilitado(UUID.fromString(client.getId()),true);assertThatThrownBy(()->decoder.decode(value)).isInstanceOf(JwtException.class);var next=emitir();
 clients.save(RegisteredClient.from(client).scope("identidade:sincronizar").build());assertThatThrownBy(()->decoder.decode(next)).isInstanceOf(JwtException.class);
 var beforeRotation=emitir();String nextSecret=UUID.randomUUID().toString();protectedValues.add(nextSecret);clients.save(RegisteredClient.from(client).clientSecret(encoder.encode(nextSecret)).build());assertThatThrownBy(()->decoder.decode(beforeRotation)).isInstanceOf(JwtException.class);assertThat(token(client.getClientId(),secret,"client_credentials","sessoes:validar").statusCode()).isEqualTo(401);}
 @Test void shouldFailClosedOnActualDatabaseOutage()throws Exception{
 jdbc.execute("ALTER TABLE oauth2_registered_client RENAME TO cliente_offline");try{assertThat(token(client.getClientId(),secret,"client_credentials","sessoes:validar").statusCode()).isEqualTo(503);}finally{jdbc.execute("ALTER TABLE cliente_offline RENAME TO oauth2_registered_client");}assertThat(decoder.decode(emitir()).getSubject()).isEqualTo(client.getClientId());}
 @Test void shouldRejectIssuanceWhenBlockingCommitsDuringCredentialVerification()throws Exception{
 var executor=Executors.newSingleThreadExecutor();try(var holder=java.sql.DriverManager.getConnection(postgres.getJdbcUrl(),postgres.getUsername(),postgres.getPassword())){
 holder.setAutoCommit(false);try(var lock=holder.prepareStatement("SELECT id FROM oauth2_registered_client WHERE id=? FOR UPDATE")){lock.setString(1,client.getId());lock.executeQuery().close();}
 var response=executor.submit(()->token(client.getClientId(),secret,"client_credentials","sessoes:validar"));
 await().atMost(Duration.ofSeconds(10)).untilAsserted(()->assertThat(jdbc.queryForObject("SELECT count(*) FROM pg_stat_activity WHERE wait_event_type='Lock' AND query LIKE 'SELECT revisao,habilitado,%FOR UPDATE%'",Long.class)).isPositive());
 try(var update=holder.prepareStatement("UPDATE oauth2_registered_client SET habilitado=false WHERE id=?")){update.setString(1,client.getId());update.executeUpdate();}holder.commit();assertThat(response.get(12,TimeUnit.SECONDS).statusCode()).isEqualTo(401);
 }finally{executor.shutdownNow();assertThat(executor.awaitTermination(10,TimeUnit.SECONDS)).isTrue();}}
 @Test void shouldNotExposeInteractiveMetadataOrAdditionalOAuthEndpoints()throws Exception{
 for(String path:List.of("/oauth2/authorize","/oauth2/introspect","/oauth2/revoke","/oauth2/device_authorization","/connect/register","/userinfo","/connect/logout","/.well-known/oauth-authorization-server","/.well-known/openid-configuration","/login")){
 var response=http.send(HttpRequest.newBuilder(uri(path)).GET().build(),HttpResponse.BodyHandlers.discarding());assertThat(response.statusCode()).isEqualTo(404);}}
 @Test void shouldProtectInternalValidationAndDistinguishInvalidSessionsFromUnavailableStorage()throws Exception{
 var bearer=emitir();String body=payload(UUID.randomUUID(),UUID.randomUUID(),"GERENTE");
 assertThat(validation(null,body).statusCode()).isEqualTo(401);
 var invalid=validation(bearer,body);assertThat(invalid.statusCode()).isEqualTo(200);assertThat(json(invalid.body()).get("valida")).isEqualTo(false);assertThat(invalid.headers().firstValue("Cache-Control").orElse("")).contains("no-store");
 for(String malformed:List.of("{}","{",body.replace("GERENTE","ADMIN"),body.substring(0,body.length()-1)+",\"extra\":true}")){
 var bad=validation(bearer,malformed);assertThat(bad.statusCode()).isEqualTo(400);assertThat(bad.body()).contains("VALIDACAO_INVALIDA");}
 clients.definirHabilitado(UUID.fromString(client.getId()),false);assertThat(validation(bearer,body).statusCode()).isEqualTo(401);
 clients.definirHabilitado(UUID.fromString(client.getId()),true);assertThat(validation(bearer,body).statusCode()).isEqualTo(401);
 var fresh=emitir();jdbc.execute("ALTER TABLE oauth2_registered_client RENAME TO cliente_offline");
 try{assertThat(validation(fresh,body).statusCode()).isEqualTo(503);}finally{jdbc.execute("ALTER TABLE cliente_offline RENAME TO oauth2_registered_client");}
 jdbc.execute("ALTER TABLE sessoes RENAME TO sessoes_offline");
 try{var unavailable=validation(fresh,body);assertThat(unavailable.statusCode()).isEqualTo(503);assertThat(unavailable.body()).contains("SERVICO_INDISPONIVEL").doesNotContain("SELECT","sessoes_offline");}finally{jdbc.execute("ALTER TABLE sessoes_offline RENAME TO sessoes");}
 }
 @Test void shouldRequireBothAuthorizedServiceIdentityAndScope()throws Exception{
 var other=RegisteredClient.withId(UUID.randomUUID().toString()).clientId("outro-service").clientName("Sintético").clientSecret(encoder.encode(secret)).clientAuthenticationMethod(ClientAuthenticationMethod.CLIENT_SECRET_BASIC).authorizationGrantType(AuthorizationGrantType.CLIENT_CREDENTIALS).scope("sessoes:validar").build();clients.save(other);clients.definirHabilitado(UUID.fromString(other.getId()),true);
 var response=token("outro-service",secret,"client_credentials","sessoes:validar");String foreign=(String)json(response.body()).get("access_token");protectedValues.add(foreign);assertThat(validation(foreign,payload(UUID.randomUUID(),UUID.randomUUID(),"GERENTE")).statusCode()).isEqualTo(403);
 clients.save(RegisteredClient.from(client).scope("identidade:sincronizar").build());var insufficient=token(client.getClientId(),secret,"client_credentials","identidade:sincronizar");String value=(String)json(insufficient.body()).get("access_token");protectedValues.add(value);assertThat(validation(value,payload(UUID.randomUUID(),UUID.randomUUID(),"GERENTE")).statusCode()).isEqualTo(403);
 var user=emissorUsuario.emitir(UUID.randomUUID(),UUID.randomUUID(),br.com.portalcolaborador.identidade.conta.Papel.GERENTE,Instant.now().plusSeconds(600),Instant.now().plusSeconds(3600));protectedValues.add(user.valor());assertThat(validation(user.valor(),payload(UUID.randomUUID(),UUID.randomUUID(),"GERENTE")).statusCode()).isEqualTo(401);
 }
 @Test void shouldConsultCommittedSessionStateWithoutPositiveCaching()throws Exception{
 UUID person=UUID.randomUUID(),account=UUID.randomUUID(),sid=UUID.randomUUID();
 try{
 new org.springframework.transaction.support.TransactionTemplate(transactionManager).executeWithoutResult(status->{
 jdbc.update("INSERT INTO protecoes_pessoa(pessoa_id) VALUES (?)",person);
 jdbc.update("INSERT INTO contas(id,pessoa_id,email_corporativo,papel,situacao_cadastral,estado_ativacao,versao_observada,versao_seguranca_efetivada,versao,criado_em,alterado_em) VALUES (?,?,?,'GERENTE','ATIVO','PENDENTE_ATIVACAO',1,0,0,now(),now())",account,person,person+"@empresa.example.com");
 jdbc.update("INSERT INTO credenciais(conta_id,senha_hash,criada_em) VALUES (?,?,now())",account,hash);
 jdbc.update("UPDATE contas SET estado_ativacao='ATIVA' WHERE id=?",account);});
 jdbc.update("INSERT INTO sessoes(id,conta_id,criado_em,renovado_em,expira_inatividade_em,expira_absoluta_em,versao_credencial) SELECT ?,?,now(),now(),now()+interval '7 days',now()+interval '30 days',versao FROM credenciais WHERE conta_id=?",sid,account,account);
 var bearer=emitir();var body=payload(person,sid,"GERENTE");assertThat(json(validation(bearer,body).body()).get("valida")).isEqualTo(true);
 assertThat(json(validation(bearer,payload(person,sid,"COLABORADOR")).body()).get("valida")).isEqualTo(false);
 assertThat(json(validation(bearer,payload(UUID.randomUUID(),sid,"GERENTE")).body()).get("valida")).isEqualTo(false);
 jdbc.update("UPDATE contas SET situacao_cadastral='INATIVO' WHERE id=?",account);
 assertThat(json(validation(bearer,body).body()).get("valida")).isEqualTo(false);
 jdbc.update("UPDATE contas SET situacao_cadastral='ATIVO' WHERE id=?",account);
 UUID restriction=UUID.randomUUID();jdbc.update("INSERT INTO restricoes_pessoa(id,pessoa_id,tipo,versao_fence) VALUES (?,?,'SEGURANCA',1)",restriction,person);
 assertThat(json(validation(bearer,body).body()).get("valida")).isEqualTo(false);
 jdbc.update("DELETE FROM restricoes_pessoa WHERE id=?",restriction);
 assertThat(json(validation(bearer,body).body()).get("valida")).isEqualTo(true);
 jdbc.update("UPDATE sessoes SET revogado_em=now(),motivo_revogacao='LOGOUT' WHERE id=?",sid);
 assertThat(json(validation(bearer,body).body()).get("valida")).isEqualTo(false);
 }finally{jdbc.update("DELETE FROM sessoes WHERE id=?",sid);jdbc.update("DELETE FROM restricoes_pessoa WHERE pessoa_id=?",person);jdbc.update("DELETE FROM contas WHERE id=?",account);jdbc.update("DELETE FROM protecoes_pessoa WHERE pessoa_id=?",person);}
 }
 private String payload(UUID person,UUID sid,String role){return "{\"pessoaId\":\""+person+"\",\"sid\":\""+sid+"\",\"papel\":\""+role+"\",\"jti\":\""+UUID.randomUUID()+"\"}";}
 private HttpResponse<String> validation(String bearer,String body)throws Exception{
 var request=HttpRequest.newBuilder(uri("/internal/v1/sessoes/validacao")).timeout(Duration.ofSeconds(12)).header("Content-Type","application/json").POST(HttpRequest.BodyPublishers.ofString(body));if(bearer!=null){request.header("Authorization","Bearer "+bearer);}return http.send(request.build(),HttpResponse.BodyHandlers.ofString());
 }

 @Test void shouldRejectBrowserRequestsEvenWithValidBasicOrBearerCredentials()throws Exception{
 String basic="Basic "+Base64.getEncoder().encodeToString((client.getClientId()+":"+secret).getBytes(java.nio.charset.StandardCharsets.UTF_8));
 var bearer=emitir();
 for(var evidence:List.of(Map.entry("Origin","https://attacker.example.com"),Map.entry("Origin","null"),Map.entry("Sec-Fetch-Site","same-origin"),Map.entry("Sec-Fetch-Mode","navigate"),Map.entry("Referer","https://attacker.example.com/form"))){
 for(String path:List.of("/oauth2/token","/internal/v1/sessoes/validacao")){
 boolean oauth=path.equals("/oauth2/token");var response=http.send(HttpRequest.newBuilder(uri(path)).timeout(Duration.ofSeconds(5)).header("Authorization",oauth?basic:"Bearer "+bearer).header("X-Portal-Service-Request","1").header(evidence.getKey(),evidence.getValue()).header("Content-Type",oauth?"application/x-www-form-urlencoded":"application/json").POST(HttpRequest.BodyPublishers.ofString(oauth?"grant_type=client_credentials&scope=sessoes%3Avalidar":payload(UUID.randomUUID(),UUID.randomUUID(),"GERENTE"))).build(),HttpResponse.BodyHandlers.ofString());
 assertThat(response.statusCode()).isEqualTo(403);assertThat(response.headers().allValues("Set-Cookie")).isEmpty();assertThat(response.headers().firstValue("Access-Control-Allow-Origin")).isEmpty();
 }}
 var missingMarker=http.send(HttpRequest.newBuilder(uri("/oauth2/token")).header("Authorization",basic).header("Content-Type","application/x-www-form-urlencoded").POST(HttpRequest.BodyPublishers.ofString("grant_type=client_credentials")).build(),HttpResponse.BodyHandlers.ofString());assertThat(missingMarker.statusCode()).isEqualTo(403);
 var jwks=http.send(HttpRequest.newBuilder(uri("/oauth2/jwks")).GET().build(),HttpResponse.BodyHandlers.ofString());assertThat(jwks.statusCode()).isEqualTo(200);
 }
 @Test void shouldOnlyAcceptHeaderBearerAndNeverCreateHttpSessionsOrEnableCors()throws Exception{
 var bearer=emitir();String body=payload(UUID.randomUUID(),UUID.randomUUID(),"GERENTE");
 for(String credential:List.of("cookie","query","form","malformed","absent")){
 var path="/internal/v1/sessoes/validacao"+(credential.equals("query")?"?access_token="+bearer:"");var request=HttpRequest.newBuilder(uri(path)).timeout(Duration.ofSeconds(5));
 if(credential.equals("cookie")){request.header("Cookie","access_token="+bearer+"; JSESSIONID=ficticio");}
 if(credential.equals("malformed")){request.header("Authorization","Bearer !");}
 boolean form=credential.equals("form");request.header("Content-Type",form?"application/x-www-form-urlencoded":"application/json");
 var response=http.send(request.POST(HttpRequest.BodyPublishers.ofString(form?"access_token="+bearer:body)).build(),HttpResponse.BodyHandlers.ofString());assertThat(response.statusCode()).isEqualTo(401);assertThat(response.headers().allValues("Set-Cookie")).isEmpty();
 }
 var cookieOnly=http.send(HttpRequest.newBuilder(uri("/oauth2/token")).header("Cookie","JSESSIONID=ficticio").header("X-Portal-Service-Request","1").header("Content-Type","application/x-www-form-urlencoded").POST(HttpRequest.BodyPublishers.ofString("grant_type=client_credentials")).build(),HttpResponse.BodyHandlers.ofString());assertThat(cookieOnly.statusCode()).isEqualTo(401);assertThat(cookieOnly.headers().allValues("Set-Cookie")).isEmpty();
 var preflight=http.send(HttpRequest.newBuilder(uri("/oauth2/token")).header("Origin","https://attacker.example.com").header("Access-Control-Request-Method","POST").header("Access-Control-Request-Headers","X-Portal-Service-Request,Authorization").method("OPTIONS",HttpRequest.BodyPublishers.noBody()).build(),HttpResponse.BodyHandlers.ofString());assertThat(preflight.statusCode()).isEqualTo(200);assertThat(preflight.headers().firstValue("Access-Control-Allow-Origin")).isEmpty();assertThat(preflight.headers().firstValue("Access-Control-Allow-Credentials")).isEmpty();assertThat(preflight.headers().firstValue("Access-Control-Allow-Headers")).isEmpty();assertThat(preflight.headers().allValues("Set-Cookie")).isEmpty();
 }

 @Test void shouldKeepTheNativeCsrfFilterInBothRestrictedChains(){
 assertThat(filterProxy.getFilterChains()).hasSize(2);
 for(var chain:filterProxy.getFilterChains()){assertThat(chain.getFilters().stream().anyMatch(org.springframework.security.web.csrf.CsrfFilter.class::isInstance)).isTrue();}
 }

}
