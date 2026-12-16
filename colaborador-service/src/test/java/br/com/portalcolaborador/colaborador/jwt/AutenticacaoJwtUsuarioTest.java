package br.com.portalcolaborador.colaborador.jwt;
import br.com.portalcolaborador.security.common.VerificacaoUsuarioIndisponivelException;
import br.com.portalcolaborador.security.common.SessaoUsuarioInvalidaException;
import br.com.portalcolaborador.security.common.AutenticacaoJwtUsuario;

import java.time.*;
import java.util.*;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.*;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.server.resource.InvalidBearerTokenException;
import org.springframework.security.oauth2.server.resource.authentication.BearerTokenAuthenticationToken;
import org.springframework.security.oauth2.jwt.*;
import static org.assertj.core.api.Assertions.*;
class AutenticacaoJwtUsuarioTest {
 @BeforeAll static void keys()throws Exception{JwtUsuarioTest.keys();}
 @AfterEach void cleanup(){SecurityContextHolder.clearContext();org.springframework.transaction.support.TransactionSynchronizationManager.clear();}
 String signed(com.nimbusds.jwt.JWTClaimsSet.Builder claims)throws Exception{return JwtUsuarioTest.sign(claims,JwtUsuarioTest.key,"k1",com.nimbusds.jose.JWSAlgorithm.RS256);}
 @Test void shouldOnlyCreateAuthenticationAfterSessionConfirmationAndIgnoreRequestDetails()throws Exception{
 var calls=new AtomicInteger();var manager=new AutenticacaoJwtUsuario(JwtUsuarioTest.decoder(Set.of()),jwt->{assertThat(SecurityContextHolder.getContext().getAuthentication()).isNull();assertThat(jwt.getSubject()).isEqualTo(JwtUsuarioTest.PERSON);assertThat(jwt.getClaimAsString("sid")).isEqualTo(JwtUsuarioTest.SID);assertThat(jwt.getId()).isNotBlank();calls.incrementAndGet();});
 var request=new BearerTokenAuthenticationToken(signed(JwtUsuarioTest.claims()));request.setDetails(Map.of("pessoaId",UUID.randomUUID(),"papel","ADMIN"));
 var first=manager.authenticate(request);assertThat(first.isAuthenticated()).isTrue();assertThat(first.getName()).isEqualTo(JwtUsuarioTest.PERSON);assertThat(first.getAuthorities()).extracting("authority").contains("ROLE_GERENTE").doesNotContain("ROLE_ADMIN","SCOPE_sessoes:validar");
 assertThat(manager.authenticate(request)).isNotSameAs(first);assertThat(calls.get()).isEqualTo(2);assertThat(SecurityContextHolder.getContext().getAuthentication()).isNull();
 assertThatThrownBy(()->manager.authenticate(first)).isInstanceOf(InvalidBearerTokenException.class);assertThat(calls.get()).isEqualTo(2);
 }
 @Test void shouldNeverQuerySessionForInvalidExpiredServiceOrMalformedClaims()throws Exception{
 var calls=new AtomicInteger();var manager=new AutenticacaoJwtUsuario(JwtUsuarioTest.decoder(Set.of()),jwt->calls.incrementAndGet());
 var values=List.of("invalid",signed(JwtUsuarioTest.claims().issueTime(Date.from(JwtUsuarioTest.NOW.minusSeconds(400))).expirationTime(Date.from(JwtUsuarioTest.NOW.minusSeconds(100)))),signed(JwtUsuarioTest.claims().claim("token_use","service")),signed(JwtUsuarioTest.claims().claim("sid","invalid")));
 for(String token:values){assertThatThrownBy(()->manager.authenticate(new BearerTokenAuthenticationToken(token))).isInstanceOf(InvalidBearerTokenException.class).hasNoCause();}
 assertThat(calls.get()).isZero();
 }
 @Test void shouldPreserveInvalidSessionAndUnavailableVerificationAsDifferentFailures()throws Exception{
 var request=new BearerTokenAuthenticationToken(signed(JwtUsuarioTest.claims()));
 var denied=new AutenticacaoJwtUsuario(JwtUsuarioTest.decoder(Set.of()),jwt->{throw new SessaoUsuarioInvalidaException();});assertThatThrownBy(()->denied.authenticate(request)).isInstanceOf(SessaoUsuarioInvalidaException.class).hasNoCause();
 var unavailable=new AutenticacaoJwtUsuario(JwtUsuarioTest.decoder(Set.of()),jwt->{throw new VerificacaoUsuarioIndisponivelException(VerificacaoUsuarioIndisponivelException.Motivo.PERSISTENCIA);});assertThatThrownBy(()->unavailable.authenticate(request)).isInstanceOf(VerificacaoUsuarioIndisponivelException.class).hasNoCause();assertThat(SecurityContextHolder.getContext().getAuthentication()).isNull();
 }
 @Test void shouldPreserveNativeJwtInfrastructureFailureWithoutLeakingCause() {
 var calls=new AtomicInteger();var manager=new AutenticacaoJwtUsuario(value->{throw new JwtException("CONTEUDO_SENSIVEL_FICTICIO");},jwt->calls.incrementAndGet());
 var failure=catchThrowable(()->manager.authenticate(new BearerTokenAuthenticationToken("opaque")));assertThat(failure).isInstanceOf(VerificacaoUsuarioIndisponivelException.class).hasMessage("VERIFICACAO_USUARIO_INDISPONIVEL").hasNoCause();assertThat(((VerificacaoUsuarioIndisponivelException)failure).motivo()).isEqualTo(VerificacaoUsuarioIndisponivelException.Motivo.MATERIAL_CRIPTOGRAFICO);assertThat(calls.get()).isZero();
 }
 @Test void shouldRejectAnExistingTransactionBeforeAnyCryptoOrRemoteWork(){
 var calls=new AtomicInteger();var manager=new AutenticacaoJwtUsuario(value->{calls.incrementAndGet();throw new BadJwtException("invalid");},jwt->calls.incrementAndGet());
 org.springframework.transaction.support.TransactionSynchronizationManager.setActualTransactionActive(true);
 var failure=catchThrowable(()->manager.authenticate(new BearerTokenAuthenticationToken("opaque")));assertThat(failure).isInstanceOf(VerificacaoUsuarioIndisponivelException.class);assertThat(((VerificacaoUsuarioIndisponivelException)failure).motivo()).isEqualTo(VerificacaoUsuarioIndisponivelException.Motivo.TRANSACAO_LOCAL);assertThat(calls.get()).isZero();
 }
}
