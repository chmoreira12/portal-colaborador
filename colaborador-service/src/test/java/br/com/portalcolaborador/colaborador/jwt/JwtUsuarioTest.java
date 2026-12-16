package br.com.portalcolaborador.colaborador.jwt;
import br.com.portalcolaborador.security.common.PerfilJwtUsuario;

import java.time.*;
import java.util.*;
import com.nimbusds.jose.*;
import com.nimbusds.jose.jwk.*;
import com.nimbusds.jose.jwk.gen.RSAKeyGenerator;
import com.nimbusds.jose.crypto.RSASSASigner;
import com.nimbusds.jwt.*;
import org.junit.jupiter.api.*;
import org.springframework.security.oauth2.jwt.*;
import org.springframework.security.oauth2.jose.jws.SignatureAlgorithm;
import static org.assertj.core.api.Assertions.*;
class JwtUsuarioTest {
 static RSAKey key,other;
 static final Instant NOW=Instant.parse("2026-12-15T12:00:00Z");static final Clock CLOCK=Clock.fixed(NOW,ZoneOffset.UTC);
 static final String PERSON=UUID.randomUUID().toString(),SID=UUID.randomUUID().toString();
 @BeforeAll static void keys()throws Exception {key=new RSAKeyGenerator(2048).keyID("k1").generate();other=new RSAKeyGenerator(2048).keyID("k2").generate();}
 static NimbusJwtDecoder decoder(Set<String> blocked){var d=NimbusJwtDecoder.withJwkSource(new com.nimbusds.jose.jwk.source.ImmutableJWKSet<com.nimbusds.jose.proc.SecurityContext>(new JWKSet(key.toPublicJWK()))).jwsAlgorithm(SignatureAlgorithm.RS256).build();PerfilJwtUsuario.configurar(d,"https://identity.example.com","portal-api",Duration.ofMinutes(5),CLOCK,blocked);return d;}
 static JWTClaimsSet.Builder claims(){return new JWTClaimsSet.Builder().issuer("https://identity.example.com").audience("portal-api").subject(PERSON).jwtID(UUID.randomUUID().toString()).issueTime(Date.from(NOW)).expirationTime(Date.from(NOW.plusSeconds(300))).claim("sid",SID).claim("roles",List.of("GERENTE"));}
 static String sign(JWTClaimsSet.Builder claims,RSAKey material,String kid,JWSAlgorithm alg)throws Exception {var jwt=new SignedJWT(new JWSHeader.Builder(alg).type(new JOSEObjectType("at+jwt")).keyID(kid).build(),claims.build());jwt.sign(new RSASSASigner(material));return jwt.serialize();}
 @Test void shouldValidateExactIssuerProfileAndConvertOnlyTheSingleRole()throws Exception {
 for(String role:List.of("GERENTE","COLABORADOR")){var jwt=decoder(Set.of()).decode(sign(claims().claim("roles",List.of(role)),key,"k1",JWSAlgorithm.RS256));var auth=PerfilJwtUsuario.authorities().convert(jwt);assertThat(auth.getName()).isEqualTo(PERSON);assertThat(auth.getAuthorities()).extracting("authority").contains("ROLE_"+role).doesNotContain("SCOPE_sessoes:validar");}
 }
 @Test void shouldRejectCryptographicAlgorithmKeyAndProfileMismatch()throws Exception {
 for(var token:List.of(sign(claims(),other,"k1",JWSAlgorithm.RS256),sign(claims(),key,"unknown",JWSAlgorithm.RS256),sign(claims(),key,"k1",JWSAlgorithm.RS512),sign(claims().issuer("https://other.example.com"),key,"k1",JWSAlgorithm.RS256),sign(claims().audience("portal-internal"),key,"k1",JWSAlgorithm.RS256))){assertThatThrownBy(()->decoder(Set.of()).decode(token)).isInstanceOf(JwtException.class);}
 }
 @Test void shouldRejectMissingMalformedAndServiceClaims()throws Exception {
 for(String field:List.of("sub","sid","jti","iat","exp","roles")){var value=sign(claims().claim(field,null),key,"k1",JWSAlgorithm.RS256);assertThatThrownBy(()->decoder(Set.of()).decode(value)).isInstanceOf(JwtException.class);}
 for(String field:List.of("sub","sid","jti")){for(String malformed:List.of("invalid","1-1-1-1-1","123E4567-E89B-12D3-A456-426614174000")){var value=sign(claims().claim(field,malformed),key,"k1",JWSAlgorithm.RS256);assertThatThrownBy(()->decoder(Set.of()).decode(value)).isInstanceOf(JwtException.class);}}
 for(Object roles:List.of(List.of("ADMIN"),List.of("GERENTE","COLABORADOR"),List.of(),"GERENTE")){var value=sign(claims().claim("roles",roles),key,"k1",JWSAlgorithm.RS256);assertThatThrownBy(()->decoder(Set.of()).decode(value)).isInstanceOf(JwtException.class);}
 for(String service:List.of("token_use","scope","scp","client_id","client_rev")){var value=sign(claims().claim(service,"service"),key,"k1",JWSAlgorithm.RS256);assertThatThrownBy(()->decoder(Set.of()).decode(value)).isInstanceOf(JwtException.class);}
 }
 @Test void shouldApplyThirtySecondSkewWithoutChangingTokenLifetime()throws Exception {
 var valid=sign(claims().issueTime(Date.from(NOW.minusSeconds(320))).expirationTime(Date.from(NOW.minusSeconds(20))),key,"k1",JWSAlgorithm.RS256);assertThat(decoder(Set.of()).decode(valid).getExpiresAt()).isEqualTo(NOW.minusSeconds(20));
 var cases=List.of(claims().issueTime(Date.from(NOW.minusSeconds(400))).expirationTime(Date.from(NOW.minusSeconds(100))),claims().issueTime(Date.from(NOW.plusSeconds(31))),claims().notBeforeTime(Date.from(NOW.plusSeconds(31))),claims().expirationTime(Date.from(NOW)),claims().expirationTime(Date.from(NOW.plusSeconds(301))),claims().notBeforeTime(Date.from(NOW.plusSeconds(301))));
 for(var c:cases){var value=sign(c,key,"k1",JWSAlgorithm.RS256);assertThatThrownBy(()->decoder(Set.of()).decode(value)).isInstanceOf(JwtException.class);}
 }
 @Test void shouldRejectCompromisedKidAndWrongType()throws Exception {
 var value=sign(claims(),key,"k1",JWSAlgorithm.RS256);assertThatThrownBy(()->decoder(Set.of("k1")).decode(value)).isInstanceOf(JwtException.class);
 for(var header:List.of(new JWSHeader.Builder(JWSAlgorithm.RS256).keyID("k1").type(JOSEObjectType.JWT).build(),new JWSHeader.Builder(JWSAlgorithm.RS256).type(new JOSEObjectType("at+jwt")).build())){
 var jwt=new SignedJWT(header,claims().build());jwt.sign(new RSASSASigner(key));assertThatThrownBy(()->decoder(Set.of()).decode(jwt.serialize())).isInstanceOf(JwtException.class);}

 }
}
