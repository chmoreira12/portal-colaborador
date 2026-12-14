package br.com.portalcolaborador.integration;

import java.math.BigInteger;
import java.nio.file.*;
import java.nio.file.attribute.PosixFilePermissions;
import java.security.KeyPairGenerator;
import java.security.interfaces.RSAPrivateCrtKey;
import java.security.interfaces.RSAPublicKey;
import java.util.*;

/** Geração explícita somente para processos efêmeros de integração, sem dependência produtiva entre aplicações. */
final class ChavesHarness {
    private ChavesHarness() { }
    static Path criar() throws Exception {
        var generator=KeyPairGenerator.getInstance("RSA");generator.initialize(2048);var pair=generator.generateKeyPair();
        var pub=(RSAPublicKey)pair.getPublic();var priv=(RSAPrivateCrtKey)pair.getPrivate();
        var key=new LinkedHashMap<String,Object>();key.put("kty","RSA");key.put("kid","e2e");key.put("use","sig");key.put("alg","RS256");
        key.put("n",base64(pub.getModulus()));key.put("e",base64(pub.getPublicExponent()));key.put("d",base64(priv.getPrivateExponent()));
        key.put("p",base64(priv.getPrimeP()));key.put("q",base64(priv.getPrimeQ()));key.put("dp",base64(priv.getPrimeExponentP()));
        key.put("dq",base64(priv.getPrimeExponentQ()));key.put("qi",base64(priv.getCrtCoefficient()));
        var file=Files.createTempFile("portal-jwt-harness-",".json");
        Files.writeString(file,new tools.jackson.databind.json.JsonMapper().writeValueAsString(Map.of("keys",List.of(key))));
        Files.setPosixFilePermissions(file,PosixFilePermissions.fromString("r--------"));return file;
    }
    private static String base64(BigInteger integer) {
        var bytes=integer.toByteArray();if(bytes[0]==0){bytes=Arrays.copyOfRange(bytes,1,bytes.length);}
        return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
    }
}
