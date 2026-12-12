package br.com.portalcolaborador.colaborador.common.http;
import java.security.Principal;
import jakarta.servlet.http.HttpServletRequest;
import br.com.portalcolaborador.colaborador.idempotencia.ContextoComando;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;
public final class AtorHttp {
    private AtorHttp() { }
    public static ContextoComando contexto(Principal principal, HttpServletRequest request) {
        return new ContextoComando(ator(principal), HeadersHttp.chave(request));
    }
    public static java.util.UUID ator(Principal principal) {
        if (principal == null) { throw new ResponseStatusException(HttpStatus.UNAUTHORIZED); }
        java.util.UUID ator;
        try { ator = HeadersHttp.uuid(principal.getName()); }
        catch (EntradaHttpInvalidaException exception) { throw new ResponseStatusException(HttpStatus.UNAUTHORIZED); }
        return ator;
    }
}
