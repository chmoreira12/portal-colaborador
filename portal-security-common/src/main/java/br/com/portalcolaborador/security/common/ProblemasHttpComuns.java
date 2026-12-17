package br.com.portalcolaborador.security.common;
import java.io.IOException;
import java.net.URI;
import java.util.*;
import jakarta.servlet.http.*;
import org.springframework.http.*;
public final class ProblemasHttpComuns {
    private static final tools.jackson.databind.json.JsonMapper JSON=new tools.jackson.databind.json.JsonMapper();
    private ProblemasHttpComuns() { }
    public static ProblemDetail criar(HttpStatusCode status,String codigo,String path,String detalhe) {
        var problem=criarDetalhado(status,detalhe,path);problem.setProperty("codigo",codigo);return problem;
    }
    public static ProblemDetail criarDetalhado(HttpStatusCode status,String detail,String path) {
        var p=ProblemDetail.forStatusAndDetail(status,detail);p.setType(URI.create("about:blank"));p.setTitle(HttpStatus.valueOf(status.value()).getReasonPhrase());p.setInstance(URI.create(path));
        String trace=org.slf4j.MDC.get("traceId");if(trace!=null && trace.matches("[a-f0-9]{32}") && !trace.equals("0".repeat(32))){p.setProperty("traceId",trace);}return p;
    }
    public static void enviar(HttpServletRequest req,HttpServletResponse res,int status,String codigo,String detalhe) throws IOException {
        var p=criar(HttpStatusCode.valueOf(status),codigo,req.getRequestURI(),detalhe);var body=new LinkedHashMap<String,Object>();
        body.put("type",p.getType().toString());body.put("title",p.getTitle());body.put("status",status);body.put("detail",p.getDetail());body.put("instance",p.getInstance().toString());body.putAll(p.getProperties());
        res.setStatus(status);res.setHeader("Cache-Control","no-store");res.setContentType("application/problem+json");res.getWriter().write(JSON.writeValueAsString(body));
    }
}
