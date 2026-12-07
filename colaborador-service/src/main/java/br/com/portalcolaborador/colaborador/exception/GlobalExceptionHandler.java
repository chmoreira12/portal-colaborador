package br.com.portalcolaborador.colaborador.exception;

import java.net.URI;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;

import org.jspecify.annotations.Nullable;
import org.springframework.context.MessageSourceResolvable;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.MediaType;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.method.ParameterErrors;
import org.springframework.web.ErrorResponse;
import org.springframework.web.HttpMediaTypeNotAcceptableException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.context.request.ServletWebRequest;
import org.springframework.web.context.request.WebRequest;
import org.springframework.web.accept.ContentNegotiationManager;
import org.springframework.web.method.annotation.HandlerMethodValidationException;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.servlet.mvc.method.annotation.ResponseEntityExceptionHandler;

@RestControllerAdvice
public class GlobalExceptionHandler extends ResponseEntityExceptionHandler {

    private final ContentNegotiationManager contentNegotiationManager;

    public GlobalExceptionHandler(ContentNegotiationManager contentNegotiationManager) {
        this.contentNegotiationManager = contentNegotiationManager;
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
            return null;
        }

        var spec = specification(status.value());
        var problem = ProblemDetail.forStatusAndDetail(status, spec.detail());
        problem.setType(URI.create("urn:portal-colaborador:problem:" + spec.type()));
        problem.setTitle(spec.title());
        problem.setInstance(instance(request));
        problem.setProperty("codigo", spec.code());
        if (status.value() == 400) {
            var errors = fieldErrors(ex);
            if (!errors.isEmpty()) {
                problem.setProperty("erros", errors);
            }
        }
        // Discard exception-provided bodies and messages, but retain MVC status and headers.
        return super.handleExceptionInternal(ex, problem, headers, status, request);
    }

    @Override
    protected ResponseEntity<Object> createResponseEntity(
            @Nullable Object body, HttpHeaders headers, HttpStatusCode status, WebRequest request) {
        var responseHeaders = new HttpHeaders();
        responseHeaders.putAll(headers);
        if (!acceptsJson(request)) {
            responseHeaders.remove(HttpHeaders.CONTENT_TYPE);
            return super.createResponseEntity(null, responseHeaders, status, request);
        }
        responseHeaders.setContentType(MediaType.APPLICATION_PROBLEM_JSON);
        return super.createResponseEntity(body, responseHeaders, status, request);
    }

    private boolean acceptsJson(WebRequest request) {
        if (!(request instanceof ServletWebRequest servletRequest)) {
            return false;
        }
        try {
            var accepted = contentNegotiationManager.resolveMediaTypes(servletRequest);
            var quality = quality(accepted, MediaType.APPLICATION_PROBLEM_JSON);
            // Match Spring MVC's ProblemDetail JSON fallback, unless explicitly excluded.
            return quality > 0 || (quality < 0 && quality(accepted, MediaType.APPLICATION_JSON) > 0);
        }
        catch (HttpMediaTypeNotAcceptableException ex) {
            return false;
        }
    }

    private static double quality(List<MediaType> accepted, MediaType representation) {
        int specificity = -1;
        double quality = -1;
        for (var type : accepted) {
            if (type.isCompatibleWith(representation)) {
                int candidate = type.isWildcardType() ? 0
                        : type.getSubtype().equals("*") ? 1 : type.isWildcardSubtype() ? 2 : 3;
                if (candidate > specificity) {
                    specificity = candidate;
                    quality = type.getQualityValue();
                }
                else if (candidate == specificity) {
                    quality = Math.max(quality, type.getQualityValue());
                }
            }
        }
        return quality;
    }

    private static URI instance(WebRequest request) {
        if (request instanceof ServletWebRequest servletRequest) {
            try {
                return URI.create(servletRequest.getRequest().getRequestURI());
            }
            catch (IllegalArgumentException ex) {
                // Do not let an invalid request path break error handling.
            }
        }
        return URI.create("/");
    }

    private static List<Map<String, String>> fieldErrors(Exception ex) {
        var errors = new ArrayList<Map<String, String>>();
        if (ex instanceof MethodArgumentNotValidException validation) {
            validation.getBindingResult().getFieldErrors()
                    .forEach(error -> errors.add(fieldError(error.getField(), error)));
        }
        else if (ex instanceof HandlerMethodValidationException validation && !validation.isForReturnValue()) {
            for (var result : validation.getParameterValidationResults()) {
                if (result instanceof ParameterErrors parameterErrors) {
                    parameterErrors.getFieldErrors()
                            .forEach(error -> errors.add(fieldError(error.getField(), error)));
                }
                else {
                    var parameter = result.getMethodParameter();
                    var annotation = parameter.getParameterAnnotation(RequestParam.class);
                    var name = annotation != null && !annotation.name().isEmpty() ? annotation.name()
                            : annotation != null && !annotation.value().isEmpty() ? annotation.value()
                            : parameter.getParameterName();
                    result.getResolvableErrors().forEach(error -> errors.add(fieldError(name, error)));
                }
            }
        }
        else if (ex instanceof MissingServletRequestParameterException missing) {
            errors.add(fieldError(missing.getParameterName(), "OBRIGATORIO", "Informe este campo."));
        }
        else if (ex instanceof MethodArgumentTypeMismatchException mismatch) {
            errors.add(fieldError(mismatch.getName(), "FORMATO_INVALIDO", "Informe um formato válido."));
        }
        return errors.stream().distinct()
                .sorted(Comparator.comparing((Map<String, String> error) -> error.get("campo"))
                        .thenComparing(error -> error.get("codigo")))
                .toList();
    }

    private static Map<String, String> fieldError(@Nullable String field, MessageSourceResolvable error) {
        var codes = error.getCodes();
        var constraint = codes == null || codes.length == 0 ? "" : codes[codes.length - 1];
        return switch (constraint) {
            case "NotNull", "NotBlank", "NotEmpty" -> fieldError(field, "OBRIGATORIO", "Informe este campo.");
            case "Size" -> fieldError(field, "TAMANHO_INVALIDO", "Verifique o tamanho deste campo.");
            case "Email", "Pattern" -> fieldError(field, "FORMATO_INVALIDO", "Informe um formato válido.");
            case "Min", "Max", "DecimalMin", "DecimalMax", "Positive", "PositiveOrZero",
                    "Negative", "NegativeOrZero", "Digits" -> fieldError(field, "VALOR_INVALIDO", "Informe um valor válido.");
            case "Past", "PastOrPresent", "Future", "FutureOrPresent" -> fieldError(field, "DATA_INVALIDA", "Informe uma data válida.");
            default -> fieldError(field, "INVALIDO", "Revise este campo.");
        };
    }

    private static Map<String, String> fieldError(@Nullable String field, String code, String message) {
        // Collection/map keys may contain submitted data; never echo arbitrary paths.
        var safeField = field != null && field.length() <= 128
                && field.matches("[A-Za-z_][A-Za-z0-9_]*(\\[[0-9]+\\])?(\\.[A-Za-z_][A-Za-z0-9_]*(\\[[0-9]+\\])?)*")
                ? field : "campo";
        return Map.of("campo", safeField, "codigo", code, "mensagem", message);
    }

    private static ProblemSpec specification(int status) {
        return switch (status) {
            case 400 -> new ProblemSpec("validacao", "Dados inválidos", "Revise os campos informados.", "VALIDACAO_INVALIDA");
            case 404 -> new ProblemSpec("recurso-nao-encontrado", "Recurso não encontrado", "O recurso solicitado não foi encontrado.", "RECURSO_NAO_ENCONTRADO");
            case 405 -> new ProblemSpec("metodo-nao-permitido", "Método não permitido", "Use um método HTTP permitido para este recurso.", "METODO_NAO_PERMITIDO");
            case 406 -> new ProblemSpec("midia-nao-aceitavel", "Representação não aceitável", "Solicite uma representação JSON compatível.", "MIDIA_NAO_ACEITAVEL");
            case 415 -> new ProblemSpec("midia-nao-suportada", "Tipo de mídia não suportado", "Use um tipo de mídia aceito para este recurso.", "MIDIA_NAO_SUPORTADA");
            case 500 -> new ProblemSpec("erro-interno", "Erro interno", "Não foi possível processar a requisição.", "ERRO_INTERNO");
            case 503 -> new ProblemSpec("servico-indisponivel", "Serviço indisponível", "Não foi possível atender à requisição no momento.", "SERVICO_INDISPONIVEL");
            default -> new ProblemSpec("erro-http", "Falha na requisição", "Não foi possível processar a requisição.", "ERRO_HTTP");
        };
    }

    private record ProblemSpec(String type, String title, String detail, String code) { }
}
