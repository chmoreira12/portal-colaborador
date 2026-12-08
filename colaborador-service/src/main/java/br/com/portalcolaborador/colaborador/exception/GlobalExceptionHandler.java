package br.com.portalcolaborador.colaborador.exception;

import java.net.URI;

import io.micrometer.tracing.Tracer;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.jspecify.annotations.Nullable;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.web.ErrorResponse;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.context.request.ServletWebRequest;
import org.springframework.web.context.request.WebRequest;
import org.springframework.web.servlet.mvc.method.annotation.ResponseEntityExceptionHandler;

@RestControllerAdvice
public class GlobalExceptionHandler extends ResponseEntityExceptionHandler {

    private static final Logger log = LoggerFactory.getLogger(GlobalExceptionHandler.class);

    private final @Nullable Tracer tracer;

    public GlobalExceptionHandler(@Nullable Tracer tracer) {
        this.tracer = tracer;
    }

    @ExceptionHandler(Exception.class)
    public @Nullable ResponseEntity<Object> handleUnexpectedException(Exception ex, WebRequest request) {
        if (ex instanceof ErrorResponse error) {
            return handleExceptionInternal(ex, null, error.getHeaders(), error.getStatusCode(), request);
        }
        return handleExceptionInternal(ex, null, new HttpHeaders(), HttpStatus.INTERNAL_SERVER_ERROR, request);
    }

    @Override
    protected @Nullable ResponseEntity<Object> handleExceptionInternal(
            Exception ex, @Nullable Object body, HttpHeaders headers, HttpStatusCode status, WebRequest request) {
        if (request instanceof ServletWebRequest servletRequest
                && servletRequest.getResponse() != null && servletRequest.getResponse().isCommitted()) {
            log.atWarn().addKeyValue("codigo", "RESPOSTA_COMPROMETIDA")
                    .log("Resposta já comprometida; tratamento HTTP não aplicado.");
            return null;
        }
        // Never copy exception messages or bodies into the public response.
        var detail = status.value() == 400
                ? "Revise os campos informados." : "Não foi possível processar a requisição.";
        var problem = ProblemDetail.forStatusAndDetail(status, detail);
        problem.setType(URI.create("about:blank"));
        problem.setProperty("codigo", switch (status.value()) {
            case 400 -> "VALIDACAO_INVALIDA";
            case 404 -> "RECURSO_NAO_ENCONTRADO";
            case 405 -> "METODO_NAO_PERMITIDO";
            case 406 -> "MIDIA_NAO_ACEITAVEL";
            case 415 -> "MIDIA_NAO_SUPORTADA";
            case 500 -> "ERRO_INTERNO";
            case 503 -> "SERVICO_INDISPONIVEL";
            default -> "ERRO_HTTP";
        });
        var span = this.tracer != null ? this.tracer.currentSpan() : null;
        if (span != null) {
            problem.setProperty("traceId", span.context().traceId());
        }
        if (status.is5xxServerError()) {
            log.atError().addKeyValue("codigo", problem.getProperties().get("codigo"))
                    .log("Falha interna no processamento da requisição.");
        }
        return super.handleExceptionInternal(ex, problem, headers, status, request);
    }
}
