package br.com.portalcolaborador.identidade.jwt;

import java.nio.file.*;
import java.nio.file.attribute.PosixFilePermission;
import java.security.Signature;
import java.security.SecureRandom;
import java.util.*;
import com.nimbusds.jose.JWSAlgorithm;
import com.nimbusds.jose.jwk.*;
import com.nimbusds.jose.jwk.source.ImmutableJWKSet;
import org.springframework.security.oauth2.jwt.*;

/** Snapshot imutável por processo. Configuração externa é substituída durante rotação autorizada. */
public final class ChavesAssinatura {
    private static final SecureRandom RANDOM=new SecureRandom();
    private final JWKSet publicas;
    private final JwtEncoder encoder;
    private final String kid;
    public ChavesAssinatura(PoliticaTokens politica) {
        try {
            var path=politica.arquivoChaves();
            if(!Files.isRegularFile(path,LinkOption.NOFOLLOW_LINKS)) { throw new IllegalArgumentException(); }
            var permissions=Files.getPosixFilePermissions(path,LinkOption.NOFOLLOW_LINKS);
            if(!permissions.contains(PosixFilePermission.OWNER_READ) || permissions.stream().anyMatch(p->!Set.of(PosixFilePermission.OWNER_READ,PosixFilePermission.GROUP_READ).contains(p))) { throw new IllegalArgumentException(); }
            byte[] bytes;
            try(var stream=Files.newInputStream(path,LinkOption.NOFOLLOW_LINKS)) { bytes=stream.readNBytes(65537); }
            JWKSet set;
            try { if(bytes.length>65536) { throw new IllegalArgumentException(); }set=JWKSet.parse(new String(bytes,java.nio.charset.StandardCharsets.UTF_8)); }
            finally { Arrays.fill(bytes,(byte)0); }
            if(set.getKeys().isEmpty() || set.getKeys().size()>10) { throw new IllegalArgumentException(); }
            var ids=new HashSet<String>();var publicKeys=new ArrayList<JWK>();RSAKey active=null;
            for(var jwk:set.getKeys()) {
                var rsa=validar(jwk,ids);
                if(rsa.isPrivate()) {
                    if(!politica.kidAtivo().equals(rsa.getKeyID()) || active!=null || (rsa.getKeyOperations()!=null && !rsa.getKeyOperations().contains(KeyOperation.SIGN))) { throw new IllegalArgumentException(); }
                    active=rsa;
                }
                publicKeys.add(new RSAKey.Builder(rsa.toRSAPublicKey()).keyID(rsa.getKeyID()).keyUse(KeyUse.SIGNATURE).algorithm(JWSAlgorithm.RS256).build());
            }
            if(active==null) { throw new IllegalArgumentException(); }
            conferirPar(active);
            publicas=new JWKSet(publicKeys);kid=active.getKeyID();
            encoder=new NimbusJwtEncoder(new ImmutableJWKSet<>(new JWKSet(active)));
        } catch(Exception invalid) { throw new IllegalStateException("CHAVES_ASSINATURA_INVALIDAS"); }
    }
    private RSAKey validar(JWK jwk,Set<String> ids) throws java.security.GeneralSecurityException,com.nimbusds.jose.JOSEException {
        if(!(jwk instanceof RSAKey rsa) || rsa.getKeyID()==null || !rsa.getKeyID().matches("[A-Za-z0-9_-]{1,64}")
            || !ids.add(rsa.getKeyID()) || (rsa.getKeyOperations()!=null && !Set.of(KeyOperation.SIGN,KeyOperation.VERIFY).containsAll(rsa.getKeyOperations())) || !JWSAlgorithm.RS256.equals(rsa.getAlgorithm()) || !KeyUse.SIGNATURE.equals(rsa.getKeyUse())
            || rsa.toRSAPublicKey().getModulus().bitLength()<2048 || rsa.toRSAPublicKey().getModulus().bitLength()>8192) { throw new IllegalArgumentException(); }
        return rsa;
    }
    private void conferirPar(RSAKey key) throws Exception {
        byte[] challenge=new byte[32];RANDOM.nextBytes(challenge);
        var signature=Signature.getInstance("SHA256withRSA");signature.initSign(key.toRSAPrivateKey());signature.update(challenge);
        byte[] proof=signature.sign();signature.initVerify(key.toRSAPublicKey());signature.update(challenge);
        if(!signature.verify(proof)) { throw new IllegalArgumentException(); }
    }
    public Map<String,Object> jwks() { return publicas.toJSONObject(); }
    public com.nimbusds.jose.jwk.source.JWKSource<com.nimbusds.jose.proc.SecurityContext> publicSource() {return new ImmutableJWKSet<>(publicas);}
    JwtEncoder encoder() { return encoder; }
    public String kid() { return kid; }
    @Override public String toString() { return "CHAVES_PROTEGIDAS"; }
}
