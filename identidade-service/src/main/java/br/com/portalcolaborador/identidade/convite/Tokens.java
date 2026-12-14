package br.com.portalcolaborador.identidade.convite;
import java.security.*;
import java.nio.charset.StandardCharsets;
import java.util.*;
import org.springframework.stereotype.Component;
@Component
public class Tokens {
    private final SecureRandom random=new SecureRandom();
    public Gerado gerar() {
        byte[] bytes=new byte[32];random.nextBytes(bytes);String token=Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
        Arrays.fill(bytes,(byte)0);return new Gerado(token,hash(token));
    }
    public String hash(String token) {
        if(token==null || !token.matches("[A-Za-z0-9_-]{43}")
            || !Base64.getUrlEncoder().withoutPadding().encodeToString(Base64.getUrlDecoder().decode(token)).equals(token)) { throw new ConviteInvalidoException(); }
        try { return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(token.getBytes(StandardCharsets.US_ASCII))); }
        catch(NoSuchAlgorithmException ex) { throw new IllegalStateException("SHA256_INDISPONIVEL"); }
    }
    public static final class Gerado {
        private final String valor,hash;
        Gerado(String valor,String hash) { this.valor=valor;this.hash=hash; }
        public String valor() { return valor; } public String hash() { return hash; }
        @Override public String toString() { return "TOKEN_PROTEGIDO"; }
    }
}
