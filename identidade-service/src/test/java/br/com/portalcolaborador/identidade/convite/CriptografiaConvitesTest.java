package br.com.portalcolaborador.identidade.convite;
import java.util.*;
import org.junit.jupiter.api.Test;
import static org.assertj.core.api.Assertions.*;
class CriptografiaConvitesTest {
    private ConfiguracaoConvites.Parametros parametros() {
        var p=new ConfiguracaoConvites.Parametros();p.setChave(ConfiguracaoTesteConvites.CHAVE);p.setVersaoChave("teste");return p;
    }
    @Test void shouldAuthenticateMaterialAndUseDifferentNonces() {
        var crypto=new CriptografiaConvites(new ConfiguracaoConvites.ConfiguracaoValidada(parametros()));
        var id=UUID.randomUUID();var conta=UUID.randomUUID();var convite=UUID.randomUUID();var token=new Tokens().gerar().valor();
        var first=crypto.cifrar(token,id,conta,convite);var second=crypto.cifrar(token,id,conta,convite);
        assertThat(crypto.decifrar(first,id,conta,convite).equals(token)).isTrue();assertThat(Arrays.equals(first.nonce(),second.nonce())).isFalse();
        byte[] modified=first.cifra();modified[0]^=1;
        assertThatThrownBy(()->crypto.decifrar(new CriptografiaConvites.Material(modified,first.nonce(),first.versao()),id,conta,convite)).hasMessage("MATERIAL_CONVITE_INVALIDO");
        byte[] nonce=first.nonce();nonce[0]^=1;
        assertThatThrownBy(()->crypto.decifrar(new CriptografiaConvites.Material(first.cifra(),nonce,first.versao()),id,conta,convite)).hasMessage("MATERIAL_CONVITE_INVALIDO");
        assertThatThrownBy(()->crypto.decifrar(first,UUID.randomUUID(),conta,convite)).hasMessage("MATERIAL_CONVITE_INVALIDO");
        assertThatThrownBy(()->crypto.decifrar(first,id,UUID.randomUUID(),convite)).hasMessage("MATERIAL_CONVITE_INVALIDO");
        assertThatThrownBy(()->crypto.decifrar(first,id,conta,UUID.randomUUID())).hasMessage("MATERIAL_CONVITE_INVALIDO");
    }
    @Test void shouldReadPreviousVersionOnlyWithExplicitOldKey() {
        var p=parametros();var id=UUID.randomUUID();var a=UUID.randomUUID();var t=UUID.randomUUID();
        var original=new CriptografiaConvites(new ConfiguracaoConvites.ConfiguracaoValidada(p));var data=original.cifrar(new Tokens().gerar().valor(),id,a,t);
        p.setVersaoChave("nova");p.setChave(Base64.getEncoder().encodeToString(java.security.SecureRandom.getSeed(32)));
        var rotated=new CriptografiaConvites(new ConfiguracaoConvites.ConfiguracaoValidada(p));
        assertThatThrownBy(()->rotated.decifrar(data,id,a,t)).hasMessage("MATERIAL_CONVITE_INVALIDO");
        p.getChavesAnteriores().put("teste",ConfiguracaoTesteConvites.CHAVE);
        assertThat(new CriptografiaConvites(new ConfiguracaoConvites.ConfiguracaoValidada(p)).decifrar(data,id,a,t).length()).isEqualTo(43);
    }
    @Test void shouldRejectInvalidKeyWithoutLeakingValue() {
        var p=parametros();p.setChave("invalid-key");
        assertThatThrownBy(()->new CriptografiaConvites(new ConfiguracaoConvites.ConfiguracaoValidada(p))).hasMessage("CHAVE_CONVITES_INVALIDA").hasNoCause();
    }
}
