package br.com.portalcolaborador.identidade.interno;

import br.com.portalcolaborador.security.common.ProblemasHttpComuns;
import java.io.IOException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.ProblemDetail;

public final class ProblemasInternos {
    private static final String DETALHE = "Não foi possível concluir a solicitação.";
    private ProblemasInternos() { }

    public static ProblemDetail criar(HttpStatusCode status,String codigo,String path) {
        return ProblemasHttpComuns.criar(status,codigo,path,DETALHE);
    }

    public static void enviar(HttpServletRequest req,HttpServletResponse res,int status,String codigo) throws IOException {
        ProblemasHttpComuns.enviar(req,res,status,codigo,DETALHE);
    }
}
