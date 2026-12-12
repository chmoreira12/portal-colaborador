package br.com.portalcolaborador.colaborador.common.http;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.data.domain.Sort;
import static org.assertj.core.api.Assertions.*;
class ContratosHttpTest {
    @Test
    void shouldUseStrongCanonicalEtagAndRejectAbsentOrMultipleHeaders() {
        assertThat(HeadersHttp.etag(3L)).isEqualTo("\"v3\"");
        var request = new MockHttpServletRequest();
        assertThatThrownBy(() -> HeadersHttp.versaoEsperada(request)).isInstanceOf(PrecondicaoObrigatoriaException.class);
        request.addHeader("If-Match", "\"v3\"");
        assertThat(HeadersHttp.versaoEsperada(request)).isEqualTo(3);
        request.addHeader("If-Match", "\"v3\"");
        assertThatThrownBy(() -> HeadersHttp.versaoEsperada(request)).isInstanceOf(EntradaHttpInvalidaException.class);
        assertThatThrownBy(() -> HeadersHttp.chave(new MockHttpServletRequest())).isInstanceOf(EntradaHttpInvalidaException.class);
        var key = UUID.randomUUID();var header = new MockHttpServletRequest();header.addHeader("Idempotency-Key", key.toString());
        assertThat(HeadersHttp.chave(header)).isEqualTo(key);
        header.addHeader("Idempotency-Key", key.toString());
        assertThatThrownBy(() -> HeadersHttp.chave(header)).isInstanceOf(EntradaHttpInvalidaException.class);
    }
    @ParameterizedTest
    @ValueSource(strings = {"*", "W/\"v1\"", "v1", "\"v01\"", "\"v-1\"", "\"v1\",\"v2\"", "\"v9223372036854775808\"", ""})
    void shouldRejectNonCanonicalWeakAmbiguousOrOverflowedIfMatch(String value) {
        var request = new MockHttpServletRequest();request.addHeader("If-Match", value);
        assertThatThrownBy(() -> HeadersHttp.versaoEsperada(request)).isInstanceOf(EntradaHttpInvalidaException.class);
    }
    @Test
    void shouldPreserveRepeatedSortOrderAndRejectSilentlyCoercedPagination() {
        var query = new LinkedMultiValueMap<String,String>();
        var defaults = PaginacaoHttp.setores(query);
        assertThat(defaults.getPageNumber()).isZero();assertThat(defaults.getPageSize()).isEqualTo(20);
        query.add("sort", "sigla,desc");query.add("sort", "nome,asc");
        assertThat(PaginacaoHttp.setores(query).getSort().toList())
                .containsExactly(Sort.Order.desc("sigla"), Sort.Order.asc("nome"), Sort.Order.asc("id"));
        query.add("page", "1");query.add("page", "2");
        assertThatThrownBy(() -> PaginacaoHttp.setores(query)).isInstanceOf(EntradaHttpInvalidaException.class);
    }
    @ParameterizedTest
    @ValueSource(strings = {"", "-1", "+1", "1.0", " 1", "2147483648"})
    void shouldRejectInvalidPageInsteadOfFallingBackToDefault(String value) {
        var query = new LinkedMultiValueMap<String,String>();query.add("page", value);
        assertThatThrownBy(() -> PaginacaoHttp.pessoas(query)).isInstanceOf(EntradaHttpInvalidaException.class);
    }
}
