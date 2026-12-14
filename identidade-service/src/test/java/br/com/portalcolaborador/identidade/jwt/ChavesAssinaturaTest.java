package br.com.portalcolaborador.identidade.jwt;
import java.nio.file.*;
import java.util.*;
import org.junit.jupiter.api.*;
import org.junit.jupiter.api.io.TempDir;
import com.nimbusds.jose.*;
import com.nimbusds.jose.jwk.*;
import static org.assertj.core.api.Assertions.*;
class ChavesAssinaturaTest {
    @TempDir Path dir;
    @Test void shouldLoadActiveKeyAndPublicRotationKeysWithoutExposingPrivateParameters() throws Exception {
        var active=ChavesTeste.rsa("ativa",2048);var old=ChavesTeste.rsa("anterior",2048);
        var keys=new ChavesAssinatura(ChavesTeste.politica(ChavesTeste.arquivo(dir,List.of(active,old.toPublicJWK())),"ativa"));
        assertThat(keys.kid()).isEqualTo("ativa");assertThat(keys.toString()).isEqualTo("CHAVES_PROTEGIDAS");
        var publicSet=JWKSet.parse(keys.jwks());assertThat(publicSet.getKeys()).hasSize(2);
        assertThat(publicSet.getKeys()).allMatch(k->!k.isPrivate() && JWSAlgorithm.RS256.equals(k.getAlgorithm()));
        assertThat(keys.jwks().toString().contains(active.getPrivateExponent().toString())).isFalse();
    }
    @Test void shouldRejectWeakDuplicateAbsentActiveAndIncompatibleKeys() throws Exception {
        var active=ChavesTeste.rsa("ativa",2048);var weak=ChavesTeste.rsa("ativa",1024);
        var wrongAlg=new RSAKey.Builder(active).algorithm(JWSAlgorithm.RS512).build();
        for(var keys:List.of(List.<JWK>of(weak),List.<JWK>of(active,active.toPublicJWK()),List.<JWK>of(active.toPublicJWK()),List.<JWK>of(wrongAlg),List.<JWK>of(new RSAKey.Builder(active).keyOperations(Set.of(KeyOperation.VERIFY)).build()))) {
            var path=ChavesTeste.arquivo(dir,keys);
            assertThatThrownBy(()->new ChavesAssinatura(ChavesTeste.politica(path,"ativa"))).hasMessage("CHAVES_ASSINATURA_INVALIDAS").hasNoCause();
        }
        // Nimbus já rejeita use/ops inconsistentes no builder; entrada externa inválida deve ser JSON real.
        var json=new tools.jackson.databind.json.JsonMapper();
        var raw=json.readTree(new JWKSet(active).toString(false));
        ((tools.jackson.databind.node.ObjectNode)raw.path("keys").get(0)).putArray("key_ops").add("encrypt");
        var invalidOps=dir.resolve("operacoes-invalidas.json");Files.writeString(invalidOps,json.writeValueAsString(raw));
        Files.setPosixFilePermissions(invalidOps,java.nio.file.attribute.PosixFilePermissions.fromString("r--------"));
        assertThatThrownBy(()->new ChavesAssinatura(ChavesTeste.politica(invalidOps,"ativa"))).hasMessage("CHAVES_ASSINATURA_INVALIDAS").hasNoCause();
        var path=ChavesTeste.arquivo(dir,List.of(active));
        assertThatThrownBy(()->new ChavesAssinatura(ChavesTeste.politica(path,"ausente"))).hasMessage("CHAVES_ASSINATURA_INVALIDAS");
    }
    @Test void shouldRejectMismatchedPrivateKeyAndUnsafeOrMissingFiles() throws Exception {
        var first=ChavesTeste.rsa("ativa",2048);var other=ChavesTeste.rsa("outra",2048);
        var mismatch=new RSAKey.Builder(first.toRSAPublicKey()).privateKey(other.toRSAPrivateKey()).keyID("ativa").keyUse(KeyUse.SIGNATURE).algorithm(JWSAlgorithm.RS256).build();
        var path=ChavesTeste.arquivo(dir,List.of(mismatch));
        assertThatThrownBy(()->new ChavesAssinatura(ChavesTeste.politica(path,"ativa"))).hasMessage("CHAVES_ASSINATURA_INVALIDAS");
        Files.setPosixFilePermissions(path,java.nio.file.attribute.PosixFilePermissions.fromString("rw-------"));
        assertThatThrownBy(()->new ChavesAssinatura(ChavesTeste.politica(path,"ativa"))).hasMessage("CHAVES_ASSINATURA_INVALIDAS");
        assertThatThrownBy(()->new ChavesAssinatura(ChavesTeste.politica(dir.resolve("ausente"),"ativa"))).hasMessage("CHAVES_ASSINATURA_INVALIDAS");
    }
    @Test void shouldRejectMissingOrIncoherentConfigurationWithoutEchoingValues() {
        assertThatThrownBy(()->new PoliticaTokens(null,null,null,null,null,null,null)).hasMessage("CONFIGURACAO_TOKENS_INVALIDA").hasNoCause();
        assertThatThrownBy(()->new PoliticaTokens("http://identity.example.com","portal",dir,"ativa",java.time.Duration.ofMinutes(20),null,null)).hasMessage("CONFIGURACAO_TOKENS_INVALIDA");
        assertThatThrownBy(()->new PoliticaTokens("https://identity.example.com","portal",dir,"ativa",null,java.time.Duration.ofDays(40),null)).hasMessage("CONFIGURACAO_TOKENS_INVALIDA");
    }
}
