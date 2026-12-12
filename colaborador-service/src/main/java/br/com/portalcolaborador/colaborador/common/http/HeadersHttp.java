package br.com.portalcolaborador.colaborador.common.http;
import java.util.Collections;
import java.util.UUID;
import java.util.regex.Pattern;
import jakarta.servlet.http.HttpServletRequest;

public final class HeadersHttp {
    private static final Pattern ETAG = Pattern.compile("\"v(0|[1-9][0-9]*)\"");
    private static final Pattern UUID_CANONICO = Pattern.compile("[0-9a-fA-F]{8}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{12}");
    private HeadersHttp() { }
    public static String etag(Long versao) {
        if (versao == null || versao < 0) { throw new IllegalArgumentException("Versão cadastral inválida."); }
        return "\"v" + versao + "\"";
    }
    public static long versaoEsperada(HttpServletRequest request) {
        var values = Collections.list(request.getHeaders("If-Match"));
        if (values.isEmpty()) { throw new PrecondicaoObrigatoriaException(); }
        if (values.size() != 1) { throw new EntradaHttpInvalidaException(); }
        var match = ETAG.matcher(values.getFirst());
        if (!match.matches()) { throw new EntradaHttpInvalidaException(); }
        try { return Long.parseLong(match.group(1)); }
        catch (NumberFormatException exception) { throw new EntradaHttpInvalidaException(); }
    }
    public static UUID chave(HttpServletRequest request) {
        var values = Collections.list(request.getHeaders("Idempotency-Key"));
        if (values.size() != 1) { throw new EntradaHttpInvalidaException(); }
        return uuid(values.getFirst());
    }
    public static UUID uuid(String value) {
        if (value == null || !UUID_CANONICO.matcher(value).matches()) { throw new EntradaHttpInvalidaException(); }
        return UUID.fromString(value);
    }
}
