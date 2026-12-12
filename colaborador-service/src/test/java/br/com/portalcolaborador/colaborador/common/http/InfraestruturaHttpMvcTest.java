package br.com.portalcolaborador.colaborador.common.http;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.web.bind.annotation.*;
import org.springframework.test.web.servlet.MockMvc;
import br.com.portalcolaborador.colaborador.exception.GlobalExceptionHandler;
import br.com.portalcolaborador.colaborador.setor.dto.SetorCreateRequest;
import br.com.portalcolaborador.colaborador.setor.exception.*;
import br.com.portalcolaborador.colaborador.pessoa.exception.DadosPessoaDuplicadosException;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(InfraestruturaHttpMvcTest.Fixture.class)
@Import({InfraestruturaHttpMvcTest.Fixture.class, GlobalExceptionHandler.class})
class InfraestruturaHttpMvcTest {
    @Autowired private MockMvc mvc;
    @RestController
    static class Fixture {
        @GetMapping("/test/http/version") long version(HttpServletRequest request) { return HeadersHttp.versaoEsperada(request); }
        @GetMapping("/test/http/failure") void failure(@RequestParam("code") String code) {
            if (code.equals("missing")) { throw new SetorNaoEncontradoException(); }
            if (code.equals("stale")) { throw new VersaoDesatualizadaException(); }
            throw new DadosPessoaDuplicadosException("CPF_DUPLICADO", new IllegalStateException("SQL cpf=52998224725 email=ficticio@empresa.example.com"));
        }
        @PostMapping("/test/http/body") void body(@Valid @RequestBody SetorCreateRequest body) { }
    }
    @Test
    void shouldSanitizeDomainFailuresAndPreservePreconditions() throws Exception {
        mvc.perform(get("/test/http/version")).andExpect(status().is(428)).andExpect(jsonPath("$.codigo").value("PRECONDICAO_OBRIGATORIA"));
        mvc.perform(get("/test/http/failure").param("code","missing")).andExpect(status().isNotFound()).andExpect(jsonPath("$.codigo").value("RECURSO_NAO_ENCONTRADO"));
        mvc.perform(get("/test/http/failure").param("code","stale")).andExpect(status().isPreconditionFailed()).andExpect(jsonPath("$.codigo").value("VERSAO_DESATUALIZADA"));
        mvc.perform(get("/test/http/failure").param("code","duplicate")).andExpect(status().isConflict())
                .andExpect(content().contentTypeCompatibleWith("application/problem+json")).andExpect(jsonPath("$.codigo").value("CPF_DUPLICADO"))
                .andExpect(content().string(org.hamcrest.Matchers.not(org.hamcrest.Matchers.containsString("52998224725"))));
    }
    @Test
    void shouldRejectUnknownOrNonEditableBodyFields() throws Exception {
        mvc.perform(post("/test/http/body").contentType("application/json")
                .content("{\"nome\":\"Nome\",\"sigla\":\"TI\",\"situacao\":\"ATIVO\",\"papel\":\"GERENTE\"}"))
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.codigo").value("VALIDACAO_INVALIDA"));
    }
}
