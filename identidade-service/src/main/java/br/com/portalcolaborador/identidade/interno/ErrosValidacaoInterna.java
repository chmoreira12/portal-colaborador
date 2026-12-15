package br.com.portalcolaborador.identidade.interno;
import org.springframework.http.*;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.context.request.*;
import org.springframework.web.servlet.mvc.method.annotation.ResponseEntityExceptionHandler;
import br.com.portalcolaborador.identidade.autenticacao.AutenticacaoIndisponivelException;
@RestControllerAdvice(assignableTypes=ValidacaoSessaoController.class)
public class ErrosValidacaoInterna extends ResponseEntityExceptionHandler {
    @Override protected ResponseEntity<Object> handleExceptionInternal(Exception ex,Object body,HttpHeaders headers,HttpStatusCode status,WebRequest request) {
        var copy=new HttpHeaders();copy.putAll(headers);copy.setContentType(MediaType.APPLICATION_PROBLEM_JSON);copy.setCacheControl("no-store");
        return new ResponseEntity<>(ProblemasInternos.criar(status,"VALIDACAO_INVALIDA",((ServletWebRequest)request).getRequest().getRequestURI()),copy,status);
    }
    @ExceptionHandler(AutenticacaoIndisponivelException.class)
    ResponseEntity<ProblemDetail> indisponivel(AutenticacaoIndisponivelException ex,ServletWebRequest request) {
        return ResponseEntity.status(503).cacheControl(CacheControl.noStore()).body(ProblemasInternos.criar(HttpStatus.SERVICE_UNAVAILABLE,"SERVICO_INDISPONIVEL",request.getRequest().getRequestURI()));
    }
    @ExceptionHandler(Exception.class)
    ResponseEntity<ProblemDetail> inesperado(Exception ex,ServletWebRequest request) {
        return ResponseEntity.internalServerError().cacheControl(CacheControl.noStore()).body(ProblemasInternos.criar(HttpStatus.INTERNAL_SERVER_ERROR,"ERRO_INTERNO",request.getRequest().getRequestURI()));
    }
}
