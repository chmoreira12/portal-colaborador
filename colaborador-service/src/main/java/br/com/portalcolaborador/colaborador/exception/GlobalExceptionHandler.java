package br.com.portalcolaborador.colaborador.exception;

import br.com.portalcolaborador.colaborador.common.http.*;
import br.com.portalcolaborador.colaborador.idempotencia.ChaveIdempotenciaConflitanteException;
import br.com.portalcolaborador.colaborador.pessoa.exception.*;
import br.com.portalcolaborador.colaborador.setor.exception.*;
import jakarta.validation.ConstraintViolationException;
import jakarta.validation.ElementKind;

import io.micrometer.tracing.Tracer;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.jspecify.annotations.Nullable;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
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
        var status = switch (ex) {
            case org.springframework.security.access.AccessDeniedException ignored -> HttpStatus.FORBIDDEN;
            case SetorNaoEncontradoException ignored -> HttpStatus.NOT_FOUND;
            case PessoaNaoEncontradaException ignored -> HttpStatus.NOT_FOUND;
            case SiglaDuplicadaException ignored -> HttpStatus.CONFLICT;
            case DadosPessoaDuplicadosException duplicated -> codigoDuplicidade(duplicated).equals("ERRO_INTERNO") ? HttpStatus.INTERNAL_SERVER_ERROR : HttpStatus.CONFLICT;
            case SetorInativoException ignored -> HttpStatus.CONFLICT;
            case ChaveIdempotenciaConflitanteException ignored -> HttpStatus.CONFLICT;
            case VersaoDesatualizadaException ignored -> HttpStatus.PRECONDITION_FAILED;
            case VersaoPessoaDesatualizadaException ignored -> HttpStatus.PRECONDITION_FAILED;
            case PrecondicaoObrigatoriaException ignored -> HttpStatus.PRECONDITION_REQUIRED;
            case EntradaHttpInvalidaException ignored -> HttpStatus.BAD_REQUEST;
            case ConsultaSetorInvalidaException ignored -> HttpStatus.BAD_REQUEST;
            case ConsultaPessoaInvalidaException ignored -> HttpStatus.BAD_REQUEST;
            case DominioCorporativoInvalidoException ignored -> HttpStatus.BAD_REQUEST;
            case br.com.portalcolaborador.colaborador.outbox.EmailIncompativelException ignored -> HttpStatus.BAD_REQUEST;
            case ConstraintViolationException validation -> falhaDeRetorno(validation) ? HttpStatus.INTERNAL_SERVER_ERROR : HttpStatus.BAD_REQUEST;
            default -> HttpStatus.INTERNAL_SERVER_ERROR;
        };
        return handleExceptionInternal(ex, null, new HttpHeaders(), status, request);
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
        var path = request instanceof ServletWebRequest servlet ? servlet.getRequest().getRequestURI() : "/";
        var problem = ProblemasHttp.criarDetalhado(status, detail, path);
        var codigo = switch (ex) {
            case SiglaDuplicadaException ignored -> "SIGLA_DUPLICADA";
            case DadosPessoaDuplicadosException duplicated -> codigoDuplicidade(duplicated);
            case SetorInativoException ignored -> "SETOR_INATIVO";
            case ChaveIdempotenciaConflitanteException ignored -> "CHAVE_IDEMPOTENCIA_CONFLITANTE";
            case VersaoDesatualizadaException ignored -> "VERSAO_DESATUALIZADA";
            case VersaoPessoaDesatualizadaException ignored -> "VERSAO_DESATUALIZADA";
            case PrecondicaoObrigatoriaException ignored -> "PRECONDICAO_OBRIGATORIA";
            default -> switch (status.value()) {
            case 400 -> "VALIDACAO_INVALIDA";
            case 401 -> "AUTENTICACAO_INVALIDA";
            case 403 -> "ACESSO_NEGADO";
            case 404 -> "RECURSO_NAO_ENCONTRADO";
            case 405 -> "METODO_NAO_PERMITIDO";
            case 406 -> "MIDIA_NAO_ACEITAVEL";
            case 415 -> "MIDIA_NAO_SUPORTADA";
            case 500 -> "ERRO_INTERNO";
            case 503 -> "SERVICO_INDISPONIVEL";
            default -> "ERRO_HTTP";
            };
        };
        problem.setProperty("codigo", codigo);
        var span = this.tracer != null ? this.tracer.currentSpan() : null;
        if (span != null) {
            problem.setProperty("traceId", span.context().traceId());
        }
        if (status.is5xxServerError()) {
            log.atError().addKeyValue("codigo", problem.getProperties().get("codigo"))
                    .log("Falha interna no processamento da requisição.");
        }
        var safeHeaders = new HttpHeaders();
        safeHeaders.putAll(headers);
        safeHeaders.setCacheControl("no-store");
        return super.handleExceptionInternal(ex, problem, safeHeaders, status, request);
    }
    private static String codigoDuplicidade(DadosPessoaDuplicadosException ex) {
        if (ex.getCodigo() == null) { return "ERRO_INTERNO"; }
        return switch (ex.getCodigo()) {
            case "CPF_DUPLICADO", "MATRICULA_DUPLICADA", "EMAIL_DUPLICADO" -> ex.getCodigo();
            default -> "ERRO_INTERNO";
        };
    }
    private static boolean falhaDeRetorno(ConstraintViolationException ex) {
        return ex.getConstraintViolations().stream().anyMatch(violation ->
                java.util.stream.StreamSupport.stream(violation.getPropertyPath().spliterator(), false)
                        .anyMatch(node -> node.getKind() == ElementKind.RETURN_VALUE));
    }
}
