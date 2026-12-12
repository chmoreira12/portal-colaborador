package br.com.portalcolaborador.colaborador.common.http;
import java.util.ArrayList;
import java.util.Set;
import java.util.UUID;
import br.com.portalcolaborador.colaborador.pessoa.service.PessoaPaginacao;
import br.com.portalcolaborador.colaborador.setor.service.SetorPaginacao;
import org.springframework.data.domain.*;
import org.springframework.util.MultiValueMap;

public final class PaginacaoHttp {
    private PaginacaoHttp() { }
    public static Pageable setores(MultiValueMap<String, String> query) {
        validarNomes(query, Set.of("page", "size", "sort", "nome", "sigla", "situacao"));
        return SetorPaginacao.validar(parse(query));
    }
    public static Pageable pessoas(MultiValueMap<String, String> query) {
        validarNomes(query, Set.of("page", "size", "sort", "nome", "situacao", "setorId"));
        return PessoaPaginacao.validar(parse(query));
    }
    private static void validarNomes(MultiValueMap<String, String> query, Set<String> nomes) {
        if (!nomes.containsAll(query.keySet())) { throw new EntradaHttpInvalidaException(); }
    }
    public static String unico(MultiValueMap<String, String> query, String name) {
        var values = query.get(name);
        if (values == null) { return null; }
        if (values.size() != 1 || values.getFirst() == null) { throw new EntradaHttpInvalidaException(); }
        return values.getFirst();
    }
    public static <E extends Enum<E>> E enumValue(String value, Class<E> tipo) {
        if (value == null) { return null; }
        try { return Enum.valueOf(tipo, value); }
        catch (IllegalArgumentException exception) { throw new EntradaHttpInvalidaException(); }
    }
    public static UUID setorId(MultiValueMap<String, String> query) {
        var value = unico(query, "setorId"); return value == null ? null : HeadersHttp.uuid(value);
    }
    private static int numero(String value, int padrao) {
        if (value == null) { return padrao; }
        if (!value.matches("0|[1-9][0-9]*")) { throw new EntradaHttpInvalidaException(); }
        try { return Integer.parseInt(value); }
        catch (NumberFormatException exception) { throw new EntradaHttpInvalidaException(); }
    }
    private static Pageable parse(MultiValueMap<String, String> query) {
        int page = numero(unico(query, "page"), 0), size = numero(unico(query, "size"), 20);
        if (size < 1) { throw new EntradaHttpInvalidaException(); }
        var orders = new ArrayList<Sort.Order>();
        for (var sort : query.getOrDefault("sort", java.util.List.of())) {
            if (sort == null) { throw new EntradaHttpInvalidaException(); }
            var parts = sort.split(",", -1);
            if (parts.length != 2 || !("asc".equalsIgnoreCase(parts[1]) || "desc".equalsIgnoreCase(parts[1]))) {
                throw new EntradaHttpInvalidaException();
            }
            orders.add(new Sort.Order(Sort.Direction.fromString(parts[1]), parts[0]));
        }
        return PageRequest.of(page, size, orders.isEmpty() ? Sort.unsorted() : Sort.by(orders));
    }
}
