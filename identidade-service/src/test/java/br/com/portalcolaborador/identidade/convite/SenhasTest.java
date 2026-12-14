package br.com.portalcolaborador.identidade.convite;
import org.junit.jupiter.api.Test;
import static org.assertj.core.api.Assertions.*;
class SenhasTest {
    private final Senhas senhas=new Senhas(new ConfiguracaoConvites.ConfiguracaoValidada(new ConfiguracaoConvites.Parametros()));
    @Test void shouldUseRealBcrypt12AndRandomSalt() {
        char[] password="  Minha frase única de teste  ".toCharArray();long start=System.nanoTime();
        var first=senhas.codificar(password);var second=senhas.codificar(password);
        System.out.println("BCRYPT_CUSTO12_DUAS_CODIFICACOES_MS="+(System.nanoTime()-start)/1_000_000);
        assertThat(first.startsWith("{bcrypt}$2a$12$")).isTrue();assertThat(first.equals(second)).isFalse();
        assertThat(senhas.conferir(password,first)).isTrue();assertThat(senhas.conferir("senha incorreta longa".toCharArray(),first)).isFalse();
        assertThat(senhas.conferir(new String(password).trim().toCharArray(),first)).isFalse();
    }
    @Test void shouldValidateUnicodeAndUtf8LimitsWithoutTruncation() {
        assertThatCode(()->senhas.validar(("🙂".repeat(15)).toCharArray())).doesNotThrowAnyException();
        assertThatCode(()->senhas.validar("é".repeat(36).toCharArray())).doesNotThrowAnyException();
        for(var value:new String[]{"🙂".repeat(14),"é".repeat(37),"a".repeat(73),"curta","x".repeat(15)+'\uD800'}) {
            assertThatThrownBy(()->senhas.validar(value.toCharArray())).hasMessage("SENHA_INVALIDA").hasNoCause();
        }
    }
    @Test void shouldRejectRealPublicCommonPasswordList() {
        assertThatThrownBy(()->senhas.validar("123456789987654321".toCharArray())).hasMessage("SENHA_INVALIDA");
    }
}
