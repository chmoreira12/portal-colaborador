package br.com.portalcolaborador.identidade.jwt;
import java.nio.file.*;
import java.nio.file.attribute.PosixFilePermissions;
import java.security.*;
import java.security.interfaces.RSAPublicKey;
import java.security.interfaces.RSAPrivateKey;
import java.util.List;
import com.nimbusds.jose.JWSAlgorithm;
import com.nimbusds.jose.jwk.*;
public final class ChavesTeste {
    private ChavesTeste() { }
    public static RSAKey rsa(String kid,int bits) throws Exception {
        var generator=KeyPairGenerator.getInstance("RSA");generator.initialize(bits);var pair=generator.generateKeyPair();
        return new RSAKey.Builder((RSAPublicKey)pair.getPublic()).privateKey((RSAPrivateKey)pair.getPrivate())
            .keyID(kid).keyUse(KeyUse.SIGNATURE).algorithm(JWSAlgorithm.RS256).build();
    }
    public static Path arquivo(Path dir,List<JWK> keys) throws Exception {
        var path=Files.createTempFile(dir,"jwt-teste-",".json");
        Files.writeString(path,new JWKSet(keys).toString(false));
        Files.setPosixFilePermissions(path,PosixFilePermissions.fromString("r--------"));return path;
    }
    public static PoliticaTokens politica(Path path,String active) { return new PoliticaTokens("https://identity.example.com","portal-api",path,active,null,null,null); }
}
