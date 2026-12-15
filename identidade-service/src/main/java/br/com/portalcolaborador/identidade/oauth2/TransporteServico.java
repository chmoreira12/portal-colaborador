package br.com.portalcolaborador.identidade.oauth2;
import java.io.IOException;
import jakarta.servlet.*;
import jakarta.servlet.http.*;
import org.springframework.core.env.Environment;
import org.springframework.web.filter.OncePerRequestFilter;
/** Defesa adicional: produção/homologação não processam credenciais recebidas por transporte inseguro. */
final class TransporteServico extends OncePerRequestFilter {
    private final boolean exigirTls;
    TransporteServico(Environment env) {exigirTls=java.util.Arrays.stream(env.getActiveProfiles()).anyMatch(p->p.equals("prod")||p.equals("staging"));}
    @Override protected void doFilterInternal(HttpServletRequest req,HttpServletResponse res,FilterChain chain) throws ServletException,IOException {
        if(exigirTls && !req.isSecure()) {res.setStatus(400);res.setHeader("Cache-Control","no-store");res.setContentType("application/json");res.getWriter().write("{\"error\":\"invalid_request\"}");return;}
        chain.doFilter(req,res);
    }
}
