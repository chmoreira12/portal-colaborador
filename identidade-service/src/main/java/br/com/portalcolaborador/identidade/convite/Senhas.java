package br.com.portalcolaborador.identidade.convite;

import java.nio.CharBuffer;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.*;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.*;
import org.springframework.stereotype.Component;

@Component
public class Senhas {
    private final PasswordEncoder encoder;
    private final Set<String> proibidas;
    public Senhas(ConfiguracaoConvites.ConfiguracaoValidada configuracao) {
        encoder=new DelegatingPasswordEncoder("bcrypt",Map.of("bcrypt",new BCryptPasswordEncoder(configuracao.parametros().getCusto())));
        try(var stream=Objects.requireNonNull(getClass().getResourceAsStream("/security/common-passwords.sha256"));
                var reader=new java.io.BufferedReader(new java.io.InputStreamReader(stream,StandardCharsets.US_ASCII))) {
            proibidas=Set.copyOf(reader.lines().toList());
            if(proibidas.size()<90000 || proibidas.stream().anyMatch(s->!s.matches("[a-f0-9]{64}"))) { throw new IllegalStateException(); }
        } catch(Exception ex) { throw new IllegalStateException("LISTA_SENHAS_INDISPONIVEL"); }
    }
    public void validar(char[] senha) {
        if(senha==null || senha.length>72 || Character.codePointCount(senha,0,senha.length)<15) { throw invalida(); }
        byte[] bytes=null;
        try {
            var buffer=StandardCharsets.UTF_8.newEncoder().encode(CharBuffer.wrap(senha));
            if(buffer.remaining()>72) { throw invalida(); }
            bytes=new byte[buffer.remaining()];buffer.get(bytes);
            if(proibidas.contains(HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(bytes)))) { throw invalida(); }
        } catch(java.nio.charset.CharacterCodingException ex) { throw invalida(); }
        catch(java.security.NoSuchAlgorithmException ex) { throw new IllegalStateException("SHA256_INDISPONIVEL"); }
        finally { if(bytes!=null) { Arrays.fill(bytes,(byte)0); } }
    }
    public PasswordEncoder encoderAutenticacao() { return encoder; }
    public String codificar(char[] senha) { validar(senha);return encoder.encode(CharBuffer.wrap(senha)); }
    public boolean conferir(char[] senha,String hash) { return senha!=null && encoder.matches(CharBuffer.wrap(senha),hash); }
    private IllegalArgumentException invalida() { return new IllegalArgumentException("SENHA_INVALIDA"); }
}
