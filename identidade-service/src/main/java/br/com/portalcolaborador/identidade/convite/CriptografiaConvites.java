package br.com.portalcolaborador.identidade.convite;
import javax.crypto.Cipher;
import javax.crypto.spec.*;
import java.security.*;
import java.nio.charset.StandardCharsets;
import java.util.*;
import org.springframework.stereotype.Component;
@Component
public class CriptografiaConvites {
    private final SecureRandom random=new SecureRandom();
    private final String versao;
    private final Map<String,SecretKeySpec> chaves;
    public CriptografiaConvites(ConfiguracaoConvites.ConfiguracaoValidada config) {
        var p=config.parametros();versao=p.getVersaoChave();var keys=new HashMap<String,SecretKeySpec>();
        try {
            keys.put(versao,chave(p.getChave()));
            for(var e:p.getChavesAnteriores().entrySet()) {
                if(!e.getKey().matches("[a-zA-Z0-9_-]{1,40}") || keys.containsKey(e.getKey())) { throw new IllegalArgumentException(); }
                keys.put(e.getKey(),chave(e.getValue()));
            }
            chaves=Map.copyOf(keys);
        } catch(RuntimeException ex) { throw new IllegalStateException("CHAVE_CONVITES_INVALIDA"); }
    }
    private SecretKeySpec chave(String value) {
        byte[] bytes=Base64.getDecoder().decode(value);
        if(bytes.length!=32) { throw new IllegalArgumentException(); }
        try { return new SecretKeySpec(bytes,"AES"); } finally { Arrays.fill(bytes,(byte)0); }
    }
    public Material cifrar(String token,UUID id,UUID conta,UUID convite) {
        byte[] nonce=new byte[12];random.nextBytes(nonce);
        return new Material(operar(Cipher.ENCRYPT_MODE,token.getBytes(StandardCharsets.US_ASCII),nonce,versao,id,conta,convite),nonce,versao);
    }
    public String decifrar(Material material,UUID id,UUID conta,UUID convite) {
        byte[] plain=operar(Cipher.DECRYPT_MODE,material.cifra(),material.nonce(),material.versao(),id,conta,convite);
        try { return new String(plain,StandardCharsets.US_ASCII); } finally { Arrays.fill(plain,(byte)0); }
    }
    private byte[] operar(int mode,byte[] bytes,byte[] nonce,String version,UUID id,UUID conta,UUID convite) {
        try {
            if(nonce.length!=12 || !chaves.containsKey(version)) { throw new GeneralSecurityException(); }
            var cipher=Cipher.getInstance("AES/GCM/NoPadding");cipher.init(mode,chaves.get(version),new GCMParameterSpec(128,nonce));
            cipher.updateAAD(("ATIVACAO:v1:"+id+":"+conta+":"+convite+":"+version).getBytes(StandardCharsets.US_ASCII));
            return cipher.doFinal(bytes);
        } catch(GeneralSecurityException | IllegalArgumentException ex) { throw new MaterialConviteInvalidoException(); }
    }
    public static final class Material {
        private final byte[] cifra,nonce;private final String versao;
        public Material(byte[] cifra,byte[] nonce,String versao) {this.cifra=cifra.clone();this.nonce=nonce.clone();this.versao=versao;}
        public byte[] cifra() { return cifra.clone(); }
        public byte[] nonce() { return nonce.clone(); }
        public String versao() { return versao; }
        @Override public String toString() {return "MATERIAL_PROTEGIDO";}
    }
}
