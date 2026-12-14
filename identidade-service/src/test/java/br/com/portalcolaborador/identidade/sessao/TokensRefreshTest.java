package br.com.portalcolaborador.identidade.sessao;
import org.junit.jupiter.api.Test;
import static org.assertj.core.api.Assertions.*;
class TokensRefreshTest {
    @Test void shouldGenerateIndependentOpaque256BitValuesAndOnlyCanonicalHashes() throws Exception {
        var generator=new TokensRefresh();var first=generator.gerar();var second=generator.gerar();
        assertThat(first.valor().matches("[A-Za-z0-9_-]{43}")).isTrue();assertThat(java.util.Base64.getUrlDecoder().decode(first.valor())).hasSize(32);
        assertThat(first.valor().equals(second.valor())).isFalse();assertThat(first.hash().matches("[0-9a-f]{64}")).isTrue();
        assertThat(first.hash().equals(generator.hash(first.valor()))).isTrue();assertThat(first.toString()).isEqualTo("REFRESH_PROTEGIDO");
        var digest=java.security.MessageDigest.getInstance("SHA-256").digest(first.valor().getBytes(java.nio.charset.StandardCharsets.US_ASCII));
        assertThat(java.util.HexFormat.of().formatHex(digest).equals(first.hash())).isTrue();
    }
    @Test void shouldRejectMalformedOrNoncanonicalInputBeforeLookup() {
        var generator=new TokensRefresh();
        for(var input:new String[]{null,"","a".repeat(42),"a".repeat(44),"+".repeat(43),"a".repeat(43)}) {
            assertThatThrownBy(()->generator.hash(input)).isInstanceOf(br.com.portalcolaborador.identidade.autenticacao.CredenciaisInvalidasException.class);
        }
    }
}
