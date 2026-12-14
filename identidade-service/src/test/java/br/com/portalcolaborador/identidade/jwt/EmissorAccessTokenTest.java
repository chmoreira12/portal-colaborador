package br.com.portalcolaborador.identidade.jwt;

import java.nio.file.Path;
import java.time.*;
import java.util.*;
import org.junit.jupiter.api.*;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.security.oauth2.core.*;
import org.springframework.security.oauth2.jose.jws.SignatureAlgorithm;
import org.springframework.security.oauth2.jwt.*;
import com.nimbusds.jose.*;
import com.nimbusds.jose.crypto.MACSigner;
import com.nimbusds.jose.jwk.*;
import com.nimbusds.jose.jwk.source.ImmutableJWKSet;
import com.nimbusds.jwt.*;
import br.com.portalcolaborador.identidade.conta.Papel;
import static org.assertj.core.api.Assertions.*;

class EmissorAccessTokenTest {
    @TempDir Path dir;
    private final Instant now=Instant.parse("2026-12-14T12:00:00Z");
    private NimbusJwtDecoder decoder(JWKSet keys) {
        var decoder=NimbusJwtDecoder.withJwkSource(new ImmutableJWKSet<com.nimbusds.jose.proc.SecurityContext>(keys)).jwsAlgorithm(SignatureAlgorithm.RS256).build();
        var time=new JwtTimestampValidator(Duration.ZERO);time.setClock(Clock.fixed(now,ZoneOffset.UTC));
        decoder.setJwtValidator(new DelegatingOAuth2TokenValidator<>(time,new JwtTypeValidator("at+jwt"),new JwtIssuerValidator("https://identity.example.com"),
            new JwtClaimValidator<List<String>>("aud",aud->List.of("portal-api").equals(aud))));return decoder;
    }
    private EmissorAccessToken emissor(ChavesAssinatura keys,PoliticaTokens politica) {return new EmissorAccessToken(keys.encoder(),keys,politica,Clock.fixed(now,ZoneOffset.UTC));}
    @Test void shouldSignRs256WithMandatoryMinimalClaimsAndFiveMinuteLifetime() throws Exception {
        var key=ChavesTeste.rsa("ativa",2048);var policy=ChavesTeste.politica(ChavesTeste.arquivo(dir,List.of(key)),"ativa");var keys=new ChavesAssinatura(policy);
        var person=UUID.randomUUID();var session=UUID.randomUUID();var issuer=emissor(keys,policy);
        var token=issuer.emitir(person,session,Papel.GERENTE,now.plusSeconds(604800),now.plusSeconds(2592000));
        var jwt=decoder(JWKSet.parse(keys.jwks())).decode(token.valor());
        assertThat(jwt.getHeaders()).containsEntry("alg","RS256").containsEntry("kid","ativa").containsEntry("typ","at+jwt");
        assertThat(jwt.getClaims().keySet()).containsExactlyInAnyOrder("iss","aud","sub","iat","exp","jti","sid","roles");
        assertThat(jwt.getSubject()).isEqualTo(person.toString());assertThat(jwt.getClaimAsString("sid")).isEqualTo(session.toString());
        assertThat(jwt.getClaimAsStringList("roles")).containsExactly("GERENTE");assertThat(jwt.getExpiresAt()).isEqualTo(now.plusSeconds(300));assertThat(jwt.getIssuedAt()).isEqualTo(now);
        assertThat(jwt.getId()).isNotNull();assertThat(UUID.fromString(jwt.getId())).isNotNull();assertThat(token.toString()).isEqualTo("ACCESS_TOKEN_PROTEGIDO");
        assertThat(decoder(JWKSet.parse(keys.jwks())).decode(issuer.emitir(person,session,Papel.GERENTE,now.plusSeconds(500),now.plusSeconds(1000)).valor()).getId()).isNotEqualTo(jwt.getId());
    }
    @Test void shouldLimitExpirationToSessionAndRejectExpiredContext() throws Exception {
        var policy=ChavesTeste.politica(ChavesTeste.arquivo(dir,List.of(ChavesTeste.rsa("ativa",2048))),"ativa");var issuer=emissor(new ChavesAssinatura(policy),policy);
        assertThat(issuer.emitir(UUID.randomUUID(),UUID.randomUUID(),Papel.COLABORADOR,now.plusSeconds(60),now.plusSeconds(100)).expiraEm()).isEqualTo(now.plusSeconds(60));
        assertThat(issuer.emitir(UUID.randomUUID(),UUID.randomUUID(),Papel.COLABORADOR,now.plusSeconds(100),now.plusSeconds(50)).expiraEm()).isEqualTo(now.plusSeconds(50));
        assertThatThrownBy(()->issuer.emitir(UUID.randomUUID(),UUID.randomUUID(),Papel.GERENTE,now,now.plusSeconds(100))).isInstanceOf(JwtEncodingException.class);
    }
    @Test void shouldRejectTamperingWrongKeysAndWrongAlgorithm() throws Exception {
        var key=ChavesTeste.rsa("ativa",2048);var policy=ChavesTeste.politica(ChavesTeste.arquivo(dir,List.of(key)),"ativa");var keys=new ChavesAssinatura(policy);
        var value=emissor(keys,policy).emitir(UUID.randomUUID(),UUID.randomUUID(),Papel.GERENTE,now.plusSeconds(1000),now.plusSeconds(1000)).valor();
        var wrong=decoder(new JWKSet(ChavesTeste.rsa("ativa",2048).toPublicJWK()));assertThatThrownBy(()->wrong.decode(value)).isInstanceOf(JwtException.class);
        var parts=value.split("\\.");parts[1]=Base64.getUrlEncoder().withoutPadding().encodeToString("{\"sub\":\"alterado\"}".getBytes(java.nio.charset.StandardCharsets.UTF_8));var tampered=String.join(".",parts);
        var verifier=decoder(new JWKSet(key.toPublicJWK()));assertThatThrownBy(()->verifier.decode(tampered)).isInstanceOf(JwtException.class);
        var hmac=new SignedJWT(new JWSHeader(JWSAlgorithm.HS256),new JWTClaimsSet.Builder().subject("invalido").build());hmac.sign(new MACSigner(new byte[32]));
        assertThatThrownBy(()->verifier.decode(hmac.serialize())).isInstanceOf(JwtException.class);
        var claims=JwtClaimsSet.builder().issuer("https://identity.example.com").audience(List.of("portal-api"))
            .subject(UUID.randomUUID().toString()).issuedAt(now).expiresAt(now.plusSeconds(300)).build();
        for(var header:List.of(JwsHeader.with(SignatureAlgorithm.RS256).keyId("ativa").type("JWT").build(),
                JwsHeader.with(SignatureAlgorithm.RS256).keyId("ativa").build())) {
            var wrongType=keys.encoder().encode(JwtEncoderParameters.from(header,claims));
            assertThatThrownBy(()->verifier.decode(wrongType.getTokenValue())).isInstanceOf(JwtException.class);
        }
    }
    @Test void shouldVerifyOldAndNewSignaturesWhileRotationPublicKeysCoexist() throws Exception {
        var first=ChavesTeste.rsa("primeira",2048);var second=ChavesTeste.rsa("segunda",2048);
        var p1=ChavesTeste.politica(ChavesTeste.arquivo(dir,List.of(first,second.toPublicJWK())),"primeira");var k1=new ChavesAssinatura(p1);
        var old=emissor(k1,p1).emitir(UUID.randomUUID(),UUID.randomUUID(),Papel.GERENTE,now.plusSeconds(1000),now.plusSeconds(2000));
        var p2=ChavesTeste.politica(ChavesTeste.arquivo(dir,List.of(first.toPublicJWK(),second)),"segunda");var k2=new ChavesAssinatura(p2);var verifier=decoder(JWKSet.parse(k2.jwks()));
        assertThat(verifier.decode(old.valor()).getHeaders()).containsEntry("kid","primeira");
        assertThat(verifier.decode(emissor(k2,p2).emitir(UUID.randomUUID(),UUID.randomUUID(),Papel.COLABORADOR,now.plusSeconds(1000),now.plusSeconds(2000)).valor()).getHeaders()).containsEntry("kid","segunda");
    }
}
