package br.com.portalcolaborador.identidade.oauth2;
import java.io.IOException;
import jakarta.servlet.*;
import jakarta.servlet.http.*;
import org.springframework.core.env.Environment;
import org.springframework.web.filter.OncePerRequestFilter;
/** Admissão servidor-servidor e TLS; os controles não substituem a autenticação OAuth2. */
final class TransporteServico extends OncePerRequestFilter {
    private final boolean exigirTls;
    private final boolean exigirMarcador;
    TransporteServico(Environment env,boolean exigirMarcador) {this.exigirMarcador=exigirMarcador;exigirTls=java.util.Arrays.stream(env.getActiveProfiles()).anyMatch(p->p.equals("prod")||p.equals("staging"));}
    @Override protected void doFilterInternal(HttpServletRequest req,HttpServletResponse res,FilterChain chain) throws ServletException,IOException {
        if(exigirTls && !req.isSecure()) {res.setStatus(400);res.setHeader("Cache-Control","no-store");res.setContentType("application/json");res.getWriter().write("{\"error\":\"invalid_request\"}");return;}
        if("POST".equals(req.getMethod()) && (navegador(req) || exigirMarcador && marcadorAusente(req))) {
            if(!exigirMarcador) {br.com.portalcolaborador.identidade.interno.ProblemasInternos.enviar(req,res,403,"REQUISICAO_SERVICO_INVALIDA");}
            else {res.setStatus(403);res.setHeader("Cache-Control","no-store");res.setContentType("application/json");res.getWriter().write("{\"error\":\"invalid_request\"}");}
            return;
        }
        chain.doFilter(req,res);
    }
    private static boolean navegador(HttpServletRequest req) {
        if(req.getHeader("Origin")!=null || req.getHeader("Referer")!=null){return true;}
        return java.util.Collections.list(req.getHeaderNames()).stream().anyMatch(name->name.toLowerCase(java.util.Locale.ROOT).startsWith("sec-fetch-"));
    }
    private static boolean marcadorAusente(HttpServletRequest req) {
        var values=java.util.Collections.list(req.getHeaders("X-Portal-Service-Request"));return values.size()!=1 || !"1".equals(values.getFirst());
    }
}
