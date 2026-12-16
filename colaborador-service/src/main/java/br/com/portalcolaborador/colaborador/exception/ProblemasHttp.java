package br.com.portalcolaborador.colaborador.exception;

import br.com.portalcolaborador.security.common.ProblemasHttpComuns;
import java.io.IOException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.ProblemDetail;

public final class ProblemasHttp {
    private static final String DETALHE = "Não foi possível processar a requisição.";
    private ProblemasHttp() { }

    public static ProblemDetail criar(HttpStatusCode status,String codigo,String path) {
        return ProblemasHttpComuns.criar(status,codigo,path,DETALHE);
    }

    public static ProblemDetail criarDetalhado(HttpStatusCode status,String detail,String path) {
        return ProblemasHttpComuns.criarDetalhado(status,detail,path);
    }

    public static void enviar(HttpServletRequest req,HttpServletResponse res,int status,String codigo) throws IOException {
        ProblemasHttpComuns.enviar(req,res,status,codigo,DETALHE);
    }
}
