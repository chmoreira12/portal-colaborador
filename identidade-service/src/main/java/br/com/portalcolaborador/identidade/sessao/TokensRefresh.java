package br.com.portalcolaborador.identidade.sessao;

import java.nio.charset.StandardCharsets;
import java.security.*;
import java.util.*;
import org.springframework.stereotype.Component;
import br.com.portalcolaborador.identidade.autenticacao.CredenciaisInvalidasException;

@Component
public class TokensRefresh {
    private final SecureRandom random=new SecureRandom();
    public Gerado gerar() {
        byte[] bytes=new byte[32];random.nextBytes(bytes);
        String value=Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);Arrays.fill(bytes,(byte)0);
        return new Gerado(value,hash(value));
    }
    public String hash(String value) {
        if(value==null || !value.matches("[A-Za-z0-9_-]{43}")) { throw new CredenciaisInvalidasException(); }
        byte[] bytes=Base64.getUrlDecoder().decode(value);
        try {
            if(bytes.length!=32 || !Base64.getUrlEncoder().withoutPadding().encodeToString(bytes).equals(value)) { throw new CredenciaisInvalidasException(); }
            return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(value.getBytes(StandardCharsets.US_ASCII)));
        } catch(NoSuchAlgorithmException unavailable) { throw new IllegalStateException("SHA256_INDISPONIVEL"); }
        finally { Arrays.fill(bytes,(byte)0); }
    }
    public static final class Gerado {
        @com.fasterxml.jackson.annotation.JsonIgnore
        private final String valor,hash;
        private Gerado(String valor,String hash) { this.valor=valor;this.hash=hash; }
        @com.fasterxml.jackson.annotation.JsonIgnore public String valor() { return valor; }
        @com.fasterxml.jackson.annotation.JsonIgnore public String hash() { return hash; }
        @Override public String toString() { return "REFRESH_PROTEGIDO"; }
    }
}
