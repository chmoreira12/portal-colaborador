package br.com.portalcolaborador.colaborador.jwt;
import java.net.URI;
import java.time.*;
import java.util.*;
import org.junit.jupiter.api.*;
import org.springframework.mock.env.MockEnvironment;
import br.com.portalcolaborador.colaborador.identidade.IdentidadeProperties;
import com.github.tomakehurst.wiremock.WireMockServer;
import com.nimbusds.jose.jwk.JWKSet;
import com.nimbusds.jose.JWSAlgorithm;
import static com.github.tomakehurst.wiremock.core.WireMockConfiguration.options;
import static com.github.tomakehurst.wiremock.client.WireMock.*;
import static org.assertj.core.api.Assertions.*;
class JwtUsuarioJwksTest {
 private WireMockServer server;
 @BeforeEach void start()throws Exception {JwtUsuarioTest.keys();server=new WireMockServer(options().dynamicPort());server.start();keys(JwtUsuarioTest.key);}
 @AfterEach void close(){server.stop();}
 private void keys(com.nimbusds.jose.jwk.RSAKey... keys){server.stubFor(get("/oauth2/jwks").willReturn(okJson(new JWKSet(Arrays.stream(keys).map(k->(com.nimbusds.jose.jwk.JWK)k.toPublicJWK()).toList()).toString())));}
 private IdentidadeProperties identity(){return identity(Duration.ofSeconds(2));}
 private IdentidadeProperties identity(Duration read){var base=URI.create(server.baseUrl());return new IdentidadeProperties(base,base.resolve("/oauth2/token"),"colaborador-service",UUID.randomUUID().toString(),true,Duration.ofMillis(200),read,Duration.ofSeconds(1),Duration.ofSeconds(3),Duration.ofMillis(200),Duration.ofSeconds(30),"sessoes:validar");}
 private JwtUsuarioProperties props(Set<String> blocked){return new JwtUsuarioProperties("https://identity.example.com","portal-api",URI.create(server.baseUrl()+"/oauth2/jwks"),Duration.ofMinutes(5),blocked);}
 private DecoderUsuarioRemoto decoder(){var config=props(Set.of());var env=new MockEnvironment();env.setActiveProfiles("test");config.validar(identity(),env);return new DecoderUsuarioRemoto(config,identity(),JwtUsuarioTest.CLOCK);}
 @Test void shouldFetchOnlyPublicKeysAndRecognizeNewKidWhileKeepingOldKeys()throws Exception {
 try(var decoder=decoder()){
 var old=JwtUsuarioTest.sign(JwtUsuarioTest.claims(),JwtUsuarioTest.key,"k1",JWSAlgorithm.RS256);assertThat(decoder.decode(old).getSubject()).isEqualTo(JwtUsuarioTest.PERSON);
 keys(JwtUsuarioTest.key,JwtUsuarioTest.other);var next=JwtUsuarioTest.sign(JwtUsuarioTest.claims(),JwtUsuarioTest.other,"k2",JWSAlgorithm.RS256);assertThat(decoder.decode(next).getSubject()).isEqualTo(JwtUsuarioTest.PERSON);assertThat(decoder.decode(old).getSubject()).isEqualTo(JwtUsuarioTest.PERSON);
 server.verify(2,getRequestedFor(urlEqualTo("/oauth2/jwks")));server.verify(0,getRequestedFor(urlMatching(".*well-known.*")));
 }}
 @Test void shouldDistinguishUnknownKidFromUnavailableKeyMaterialAndNeverFollowRedirects()throws Exception {
 var token=JwtUsuarioTest.sign(JwtUsuarioTest.claims(),JwtUsuarioTest.other,"k2",JWSAlgorithm.RS256);
 try(var decoder=decoder()){assertThatThrownBy(()->decoder.decode(token)).isInstanceOf(org.springframework.security.oauth2.jwt.BadJwtException.class).hasNoCause();}
 for(int status:List.of(503,302)){server.stubFor(get("/oauth2/jwks").willReturn(aResponse().withStatus(status).withHeader("Location",server.baseUrl()+"/unexpected")));try(var decoder=decoder()){assertThatThrownBy(()->decoder.decode(token)).isInstanceOf(ChavesPublicasIndisponiveisException.class).hasNoCause();}}
 server.verify(0,getRequestedFor(urlEqualTo("/unexpected")));
 }
 @Test void shouldBoundJwksTimeoutAndRejectCompromisedKid()throws Exception {
 var token=JwtUsuarioTest.sign(JwtUsuarioTest.claims(),JwtUsuarioTest.key,"k1",JWSAlgorithm.RS256);
 try(var decoder=new DecoderUsuarioRemoto(props(Set.of("k1")),identity(),JwtUsuarioTest.CLOCK)){assertThatThrownBy(()->decoder.decode(token)).isInstanceOf(org.springframework.security.oauth2.jwt.BadJwtException.class);}
 server.stubFor(get("/oauth2/jwks").willReturn(okJson("{}").withFixedDelay(2500)));
 try(var decoder=new DecoderUsuarioRemoto(props(Set.of()),identity(Duration.ofMillis(200)),JwtUsuarioTest.CLOCK)){long start=System.nanoTime();assertThatThrownBy(()->decoder.decode(token)).isInstanceOf(ChavesPublicasIndisponiveisException.class);assertThat(Duration.ofNanos(System.nanoTime()-start)).isLessThan(Duration.ofSeconds(3));}
 }
 @Test void shouldRejectUntrustedConfiguration(){var env=new MockEnvironment();env.setActiveProfiles("prod");assertThatThrownBy(()->props(Set.of()).validar(identity(),env)).isInstanceOf(IllegalArgumentException.class);var test=new MockEnvironment();test.setActiveProfiles("test");var other=new JwtUsuarioProperties("https://identity.example.com","portal-api",URI.create("https://attacker.example.com/oauth2/jwks"),Duration.ofMinutes(5),Set.of());assertThatThrownBy(()->other.validar(identity(),test)).isInstanceOf(IllegalArgumentException.class).hasMessage("DESTINO_JWKS_INVALIDO");}
}
