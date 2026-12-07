package br.com.portalcolaborador.colaborador.exception;

import java.io.IOException;
import java.util.Map;

import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.web.ErrorResponseException;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.servlet.NoHandlerFoundException;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(GlobalExceptionHandlerTest.FixtureController.class)
@Import({GlobalExceptionHandler.class, GlobalExceptionHandlerTest.FixtureController.class})
class GlobalExceptionHandlerTest {

    private static final String INTERNAL = "interno-ficticio SELECT senha FROM contas token=segredo";

    @Autowired
    private MockMvc mvc;

    @Test
    void shouldSanitizeBodyValidationAndFieldErrors() throws Exception {
        var result = mvc.perform(post("/test/body?token=segredo-na-query")
                .contentType(MediaType.APPLICATION_JSON).accept(MediaType.APPLICATION_PROBLEM_JSON)
                .content("{\"nome\":\"\",\"email\":\"dado-pessoal-ficticio\"}"));

        problem(result, 400, "VALIDACAO_INVALIDA", "/test/body")
                .andExpect(jsonPath("$.type").value("urn:portal-colaborador:problem:validacao"))
                .andExpect(jsonPath("$.title").value("Dados inválidos"))
                .andExpect(jsonPath("$.detail").value("Revise os campos informados."))
                .andExpect(jsonPath("$.erros.length()").value(2))
                .andExpect(jsonPath("$.erros[0].campo").value("email"))
                .andExpect(jsonPath("$.erros[0].codigo").value("FORMATO_INVALIDO"))
                .andExpect(jsonPath("$.erros[0].mensagem").value("Informe um formato válido."))
                .andExpect(jsonPath("$.erros[1].campo").value("nome"))
                .andExpect(jsonPath("$.erros[1].codigo").value("OBRIGATORIO"))
                .andExpect(jsonPath("$.erros[1].mensagem").value("Informe este campo."))
                .andExpect(content().string(not(containsString("dado-pessoal-ficticio"))))
                .andExpect(content().string(not(containsString("segredo-na-query"))))
                .andExpect(jsonPath("$.erros[0].rejectedValue").doesNotExist());
    }

    @Test
    void shouldValidateRequestParametersWithNativeMvcValidation() throws Exception {
        problem(mvc.perform(get("/test/query").param("pagina", "0")),
                400, "VALIDACAO_INVALIDA", "/test/query")
                .andExpect(jsonPath("$.erros[0].campo").value("pagina"))
                .andExpect(jsonPath("$.erros[0].codigo").value("VALOR_INVALIDO"));
    }

    @Test
    void shouldTreatReturnValueValidationAsServerError() throws Exception {
        problem(mvc.perform(get("/test/return")), 500, "ERRO_INTERNO", "/test/return")
                .andExpect(jsonPath("$.erros").doesNotExist());
    }

    @Test
    void shouldSanitizeMalformedJson() throws Exception {
        problem(mvc.perform(post("/test/body").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"nome\":\"dado-pessoal-ficticio\",")),
                400, "VALIDACAO_INVALIDA", "/test/body")
                .andExpect(content().string(not(containsString("dado-pessoal-ficticio"))))
                .andExpect(jsonPath("$.erros").doesNotExist());
    }

    @Test
    void shouldSanitizeInvalidParameterType() throws Exception {
        problem(mvc.perform(get("/test/query").param("pagina", "dado-pessoal-ficticio")),
                400, "VALIDACAO_INVALIDA", "/test/query")
                .andExpect(jsonPath("$.erros[0].codigo").value("FORMATO_INVALIDO"))
                .andExpect(content().string(not(containsString("dado-pessoal-ficticio"))));
    }

    @Test
    void shouldHandleMissingRequiredParameter() throws Exception {
        problem(mvc.perform(get("/test/query")), 400, "VALIDACAO_INVALIDA", "/test/query")
                .andExpect(jsonPath("$.erros[0].campo").value("pagina"))
                .andExpect(jsonPath("$.erros[0].codigo").value("OBRIGATORIO"));
    }

    @Test
    void shouldHandleUnknownResourceWithoutQueryString() throws Exception {
        problem(mvc.perform(get("/rota-inexistente?token=segredo-na-query")),
                404, "RECURSO_NAO_ENCONTRADO", "/rota-inexistente")
                .andExpect(content().string(not(containsString("segredo-na-query"))));
    }

    @Test
    void shouldHandleNoHandlerFoundWithoutExposingExceptionPath() throws Exception {
        problem(mvc.perform(get("/test/no-handler")),
                404, "RECURSO_NAO_ENCONTRADO", "/test/no-handler");
    }

    @Test
    void shouldPreserveAllowHeader() throws Exception {
        problem(mvc.perform(post("/test/query")), 405, "METODO_NAO_PERMITIDO", "/test/query")
                .andExpect(header().string(HttpHeaders.ALLOW, containsString("GET")));
    }

    @Test
    void shouldPreserveUnsupportedMediaStatusAndHeader() throws Exception {
        problem(mvc.perform(post("/test/body").contentType(MediaType.TEXT_PLAIN).content(INTERNAL)),
                415, "MIDIA_NAO_SUPORTADA", "/test/body")
                .andExpect(header().string(HttpHeaders.ACCEPT, containsString("application/json")));
    }

    @Test
    void shouldDescribeUnacceptableRepresentationWhenProblemJsonIsAccepted() throws Exception {
        problem(mvc.perform(get("/test/plain").accept(MediaType.APPLICATION_PROBLEM_JSON)),
                406, "MIDIA_NAO_ACEITAVEL", "/test/plain");
    }

    @Test
    void shouldNotForceJsonWhenClientOnlyAcceptsText() throws Exception {
        mvc.perform(get("/test/query").param("pagina", "1").accept(MediaType.TEXT_PLAIN))
                .andExpect(status().isNotAcceptable())
                .andExpect(content().string(""))
                .andExpect(header().doesNotExist(HttpHeaders.CONTENT_TYPE));
    }

    @Test
    void shouldHonorExplicitProblemJsonExclusionOverWildcard() throws Exception {
        mvc.perform(get("/test/failure").header(HttpHeaders.ACCEPT, "application/problem+json;q=0, */*;q=1"))
                .andExpect(status().isInternalServerError())
                .andExpect(content().string(""))
                .andExpect(header().doesNotExist(HttpHeaders.CONTENT_TYPE));
    }

    @Test
    void shouldPreserveValidationStatusWithoutUnacceptableBody() throws Exception {
        mvc.perform(get("/test/query").param("pagina", "0").accept(MediaType.TEXT_PLAIN))
                .andExpect(status().isBadRequest())
                .andExpect(content().string(""))
                .andExpect(header().doesNotExist(HttpHeaders.CONTENT_TYPE));
    }

    @Test
    void shouldSanitizeUnexpectedFailureAndSupportJsonClients() throws Exception {
        problem(mvc.perform(get("/test/failure?token=segredo-na-query").accept(MediaType.APPLICATION_JSON)),
                500, "ERRO_INTERNO", "/test/failure")
                .andExpect(content().string(not(containsString("segredo-na-query"))))
                .andExpect(jsonPath("$.erros").doesNotExist());
    }

    @Test
    void shouldPreserveFrameworkStatusAndRetryAfterWithoutInternalReason() throws Exception {
        problem(mvc.perform(get("/test/unavailable")), 503, "SERVICO_INDISPONIVEL", "/test/unavailable")
                .andExpect(header().string(HttpHeaders.RETRY_AFTER, "7"));
    }

    @Test
    void shouldPreserveOtherFrameworkStatus() throws Exception {
        problem(mvc.perform(get("/test/other-status")), 418, "ERRO_HTTP", "/test/other-status");
    }

    @Test
    void shouldLeaveCommittedResponseUntouched() throws Exception {
        mvc.perform(get("/test/committed"))
                .andExpect(status().isOk())
                .andExpect(content().string("resposta iniciada"));
    }

    private ResultActions problem(ResultActions result, int expectedStatus, String code, String instance) throws Exception {
        result.andExpect(status().is(expectedStatus))
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.type").isString())
                .andExpect(jsonPath("$.title").isNotEmpty())
                .andExpect(jsonPath("$.status").value(expectedStatus))
                .andExpect(jsonPath("$.detail").isNotEmpty())
                .andExpect(jsonPath("$.instance").value(instance))
                .andExpect(jsonPath("$.codigo").value(code))
                .andExpect(jsonPath("$.traceId").doesNotExist())
                .andExpect(jsonPath("$.stackTrace").doesNotExist())
                .andExpect(jsonPath("$.exception").doesNotExist())
                .andExpect(content().string(not(containsString("interno-ficticio"))))
                .andExpect(content().string(not(containsString("SELECT"))))
                .andExpect(content().string(not(containsString("segredo"))));
        assertThat(result.andReturn().getResponse().getContentAsString()).doesNotContain("br.com.portalcolaborador");
        return result;
    }

    public record Input(@NotBlank(message = INTERNAL) String nome, @Email(message = INTERNAL) String email) { }

    @RestController
    public static class FixtureController {
        @PostMapping(path = "/test/body", consumes = MediaType.APPLICATION_JSON_VALUE)
        public Input body(@Valid @RequestBody Input input) {
            return input;
        }

        @GetMapping("/test/query")
        public Map<String, Integer> query(@RequestParam("pagina") @Min(value = 1, message = INTERNAL) int pagina) {
            return Map.of("pagina", pagina);
        }

        @GetMapping("/test/return")
        @Min(value = 1, message = INTERNAL)
        public int invalidReturnValue() {
            return 0;
        }

        @GetMapping(path = "/test/plain", produces = MediaType.TEXT_PLAIN_VALUE)
        public String plain() {
            return "ok";
        }

        @GetMapping("/test/failure")
        public void failure() {
            throw new IllegalStateException(INTERNAL);
        }

        @GetMapping("/test/unavailable")
        public void unavailable() {
            var exception = new ErrorResponseException(HttpStatus.SERVICE_UNAVAILABLE);
            exception.setDetail(INTERNAL);
            exception.getHeaders().set(HttpHeaders.RETRY_AFTER, "7");
            throw exception;
        }

        @GetMapping("/test/other-status")
        public void otherStatus() {
            throw new ResponseStatusException(HttpStatus.I_AM_A_TEAPOT, INTERNAL);
        }

        @GetMapping("/test/no-handler")
        public void noHandler() throws NoHandlerFoundException {
            throw new NoHandlerFoundException("GET", "/" + INTERNAL, new HttpHeaders());
        }

        @GetMapping("/test/committed")
        public void committed(HttpServletResponse response) throws IOException {
            response.getWriter().write("resposta iniciada");
            response.flushBuffer();
            throw new IllegalStateException(INTERNAL);
        }
    }
}
