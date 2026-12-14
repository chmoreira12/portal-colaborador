package br.com.portalcolaborador.identidade.convite;
import org.junit.jupiter.api.Test;
import static org.assertj.core.api.Assertions.*;
class TokensTest {
    @Test void shouldGenerateCanonicalRandom256BitsAndOneWayHash() {
        var tokens=new Tokens();var a=tokens.gerar();var b=tokens.gerar();
        assertThat(a.valor().matches("[A-Za-z0-9_-]{43}")).isTrue();assertThat(a.valor().equals(b.valor())).isFalse();
        assertThat(a.hash().equals(tokens.hash(a.valor()))).isTrue();assertThat(a.hash().equals(a.valor())).isFalse();
        assertThat(a.toString()).isEqualTo("TOKEN_PROTEGIDO");
    }
    @Test void shouldRejectMalformedTokenWithoutReflectingInput() {
        var tokens=new Tokens();
        for(var value:new String[]{"", "private-token", "a".repeat(44),"A".repeat(42)+"B"}) {
            assertThatThrownBy(()->tokens.hash(value)).isInstanceOf(ConviteInvalidoException.class).hasMessage("CONVITE_INVALIDO").hasNoCause();
        }
    }
}
