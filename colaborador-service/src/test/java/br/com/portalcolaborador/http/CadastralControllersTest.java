package br.com.portalcolaborador.http;

import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;
import java.util.stream.Stream;
import br.com.portalcolaborador.colaborador.application.ComandosCadastrais;
import br.com.portalcolaborador.colaborador.common.dto.PageResponse;
import br.com.portalcolaborador.colaborador.idempotencia.*;
import br.com.portalcolaborador.colaborador.pessoa.dto.*;
import br.com.portalcolaborador.colaborador.pessoa.entity.*;
import br.com.portalcolaborador.colaborador.pessoa.exception.*;
import br.com.portalcolaborador.colaborador.pessoa.service.PessoaService;
import br.com.portalcolaborador.colaborador.setor.dto.*;
import br.com.portalcolaborador.colaborador.setor.entity.SituacaoSetor;
import br.com.portalcolaborador.colaborador.setor.exception.*;
import br.com.portalcolaborador.colaborador.setor.service.SetorService;
import br.com.portalcolaborador.colaborador.contracts.ContratoRest;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;
import static org.assertj.core.api.Assertions.*;
import static org.mockito.Mockito.*;
import static org.mockito.ArgumentMatchers.*;
import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(controllers = {SetorController.class, ColaboradorController.class, GerenteController.class, MeusDadosController.class}, properties = {
        "springdoc.api-docs.enabled=true", "springdoc.api-docs.version=OPENAPI_3_1",
        "springdoc.packages-to-scan=br.com.portalcolaborador.http", "springdoc.override-with-generic-response=false"
})
@org.springframework.test.context.ContextConfiguration(classes = br.com.portalcolaborador.colaborador.ColaboradorServiceApplication.class)
@Import(HttpMvcTestConfiguration.class)
class CadastralControllersTest {
    @Autowired private WebApplicationContext context;
    @MockitoBean private ComandosCadastrais comandos;
    @MockitoBean private SetorService setores;
    @MockitoBean private PessoaService pessoas;
    private MockMvc mvc;
    private final UUID id = UUID.fromString("76b986de-826f-4290-a7f2-4b9d6718e530");
    private final UUID actor = UUID.fromString("c4844900-5d53-472e-9867-cfe94866815c");
    private final UUID key = UUID.fromString("8dbc6245-10d2-4b7d-ad0c-ad96578c1d82");
    private static final String SECTOR = "{\"nome\":\"Tecnologia\",\"sigla\":\"TI\",\"descricao\":null,\"situacao\":\"ATIVO\"}";
    @BeforeEach
    void setupMvc() { mvc = MockMvcBuilders.webAppContextSetup(context).apply(springSecurity()).build(); }
    private MockHttpServletRequestBuilder admin(MockHttpServletRequestBuilder request) {
        return request.with(user(actor.toString()).roles("GERENTE")).with(csrf().asHeader());
    }
    private SetorResponse setor() { return new SetorResponse(id,"Tecnologia","TI",null,SituacaoSetor.ATIVO,Instant.parse("2026-12-12T15:00:00Z"),0L); }
    private PessoaResponse pessoa(PapelPessoa papel) { return new PessoaResponse(id,"Pessoa fictícia","52998224725","pessoa@empresa.example.com",
            "001","Cargo",papel == PapelPessoa.COLABORADOR ? actor : null,LocalDate.of(2026,1,15),null,SituacaoPessoa.ATIVO,papel,Instant.parse("2026-12-12T15:00:00Z"),0L); }
    private String pessoaJson(boolean employee) {
        return "{\"nome\":\"Pessoa fictícia\",\"cpf\":\"529.982.247-25\",\"emailCorporativo\":\"pessoa@empresa.example.com\",\"matricula\":\"001\",\"cargo\":\"Cargo\",\"setorId\":"
                + (employee ? "\""+actor+"\"" : "null") + ",\"dataAdmissao\":\"2026-01-15\",\"telefone\":null,\"situacao\":\"ATIVO\"}";
    }
    @Test
    void shouldCreateSectorUsingAuthenticatedActorAndOrchestrationOnly() throws Exception {
        when(comandos.cadastrarSetor(any(),any())).thenReturn(setor());
        var result = mvc.perform(admin(post("/api/v1/setores")).header("Idempotency-Key",key).header("X-Actor-Id",UUID.randomUUID())
                .contentType("application/json").content(SECTOR)).andExpect(status().isCreated())
                .andExpect(header().string("Location","/api/v1/setores/"+id)).andExpect(header().string("ETag","\"v0\""))
                .andReturn();
        var capture = org.mockito.ArgumentCaptor.forClass(ContextoComando.class);
        verify(comandos).cadastrarSetor(capture.capture(),any());
        assertThat(capture.getValue()).isEqualTo(new ContextoComando(actor,key));
        verifyNoInteractions(setores,pessoas);
        assertThat(ContratoRest.validarCorpo("SetorResponse",result.getResponse().getContentAsString())).isEmpty();
    }
    @ParameterizedTest
    @ValueSource(booleans = {true,false})
    void shouldCreatePeopleByRoleWithNoStoreAndWithoutClientRole(boolean employee) throws Exception {
        var path = employee ? "colaboradores" : "gerentes";
        var role = employee ? PapelPessoa.COLABORADOR : PapelPessoa.GERENTE;
        if (employee) { when(comandos.cadastrarColaborador(any(),any())).thenReturn(pessoa(role)); }
        else { when(comandos.cadastrarGerente(any(),any())).thenReturn(pessoa(role)); }
        var result = mvc.perform(admin(post("/api/v1/"+path)).header("Idempotency-Key",key)
                .contentType("application/json").content(pessoaJson(employee))).andExpect(status().isCreated())
                .andExpect(header().string("Cache-Control","no-store")).andExpect(header().string("ETag","\"v0\""))
                .andExpect(header().string("Location","/api/v1/"+path+"/"+id)).andExpect(jsonPath("$.papel").value(role.name())).andReturn();
        var actorCapture = org.mockito.ArgumentCaptor.forClass(ContextoComando.class);
        if (employee) { verify(comandos).cadastrarColaborador(actorCapture.capture(),any()); }
        else { verify(comandos).cadastrarGerente(actorCapture.capture(),any()); }
        assertThat(actorCapture.getValue()).isEqualTo(new ContextoComando(actor,key));
        verifyNoInteractions(pessoas,setores);
        assertThat(ContratoRest.validarCorpo("PessoaResponse",result.getResponse().getContentAsString())).isEmpty();
    }
    @Test
    void shouldReadDetailsListsAndPreserveRepeatedSortCriteria() throws Exception {
        when(setores.buscarPorId(id)).thenReturn(setor());
        mvc.perform(admin(get("/api/v1/setores/"+id))).andExpect(status().isOk()).andExpect(header().string("ETag","\"v0\""));
        when(setores.listar(any(),any())).thenReturn(new PageResponse<>(List.of(),0,20,0,0));
        var empty = mvc.perform(admin(get("/api/v1/setores").queryParam("sort","sigla,desc","nome,asc")))
                .andExpect(status().isOk()).andExpect(jsonPath("$.items").isEmpty()).andExpect(jsonPath("$.totalElements").value(0)).andReturn();
        var pageCapture = org.mockito.ArgumentCaptor.forClass(Pageable.class);
        verify(setores).listar(any(),pageCapture.capture());
        assertThat(pageCapture.getValue().getSort().toList()).containsExactly(Sort.Order.desc("sigla"),Sort.Order.asc("nome"),Sort.Order.asc("id"));
        assertThat(ContratoRest.validarCorpo("PaginaSetores",empty.getResponse().getContentAsString())).isEmpty();
    }
    @ParameterizedTest
    @ValueSource(booleans = {true,false})
    void shouldSegregatePersonQueriesAndNeverExposeCpfOrPhoneInSummary(boolean employee) throws Exception {
        var path = employee ? "colaboradores" : "gerentes";
        var role = employee ? PapelPessoa.COLABORADOR : PapelPessoa.GERENTE;
        var summary = new PessoaResumoResponse(id,"Pessoa fictícia","pessoa@empresa.example.com","001","Cargo",employee ? actor : null,SituacaoPessoa.ATIVO,role);
        if (employee) {
            when(pessoas.buscarColaboradorPorId(id)).thenReturn(pessoa(role));
            when(pessoas.listarColaboradores(any(),any())).thenReturn(new PageResponse<>(List.of(summary),0,20,1,1));
        } else {
            when(pessoas.buscarGerentePorId(id)).thenReturn(pessoa(role));
            when(pessoas.listarGerentes(any(),any())).thenReturn(new PageResponse<>(List.of(summary),0,20,1,1));
        }
        mvc.perform(admin(get("/api/v1/"+path+"/"+id))).andExpect(status().isOk()).andExpect(header().string("ETag","\"v0\""))
                .andExpect(header().string("Cache-Control","no-store"));
        var result = mvc.perform(admin(get("/api/v1/"+path))).andExpect(status().isOk()).andExpect(header().string("Cache-Control","no-store"))
                .andExpect(jsonPath("$.items[0].papel").value(role.name())).andExpect(jsonPath("$.items[0].cpf").doesNotExist())
                .andExpect(jsonPath("$.items[0].telefone").doesNotExist()).andExpect(jsonPath("$.items[0].versaoIntegracao").doesNotExist()).andReturn();
        assertThat(ContratoRest.validarCorpo("PaginaPessoas",result.getResponse().getContentAsString())).isEmpty();
        if (employee) { verify(pessoas,never()).buscarGerentePorId(any());verify(pessoas,never()).listarGerentes(any(),any()); }
        else { verify(pessoas,never()).buscarColaboradorPorId(any());verify(pessoas,never()).listarColaboradores(any(),any()); }
    }
    @Test
    void shouldRequireCanonicalIfMatchBeforeMutatingAndReturnUpdatedEtag() throws Exception {
        var body = "{\"nome\":\"Novo\",\"sigla\":\"NV\",\"descricao\":null}";
        mvc.perform(admin(put("/api/v1/setores/"+id)).contentType("application/json").content(body))
                .andExpect(status().is(428)).andExpect(jsonPath("$.codigo").value("PRECONDICAO_OBRIGATORIA"));
        var updated = new SetorResponse(id,"Novo","NV",null,SituacaoSetor.ATIVO,setor().criadoEm(),1L);
        when(setores.atualizar(eq(id),eq(0L),any())).thenReturn(updated);
        mvc.perform(admin(put("/api/v1/setores/"+id)).header("If-Match","\"v0\"").contentType("application/json").content(body))
                .andExpect(status().isOk()).andExpect(header().string("ETag","\"v1\""));
        verify(setores).atualizar(eq(id),eq(0L),any());
        when(setores.alterarSituacao(eq(id),eq(1L),any())).thenReturn(new SetorResponse(id,"Novo","NV",null,SituacaoSetor.INATIVO,setor().criadoEm(),2L));
        mvc.perform(admin(patch("/api/v1/setores/"+id+"/situacao")).header("If-Match","\"v1\"")
                .contentType("application/json").content("{\"situacao\":\"INATIVO\"}"))
                .andExpect(status().isOk()).andExpect(header().string("ETag","\"v2\""));
        verifyNoInteractions(comandos);
    }
    @ParameterizedTest
    @ValueSource(strings = {"*","W/\"v1\"","\"v01\"","\"v9223372036854775808\"","\"v1\",\"v2\""})
    void shouldRejectInvalidIfMatchThroughMvc(String value) throws Exception {
        mvc.perform(admin(patch("/api/v1/setores/"+id+"/situacao")).header("If-Match",value).contentType("application/json")
                .content("{\"situacao\":\"ATIVO\"}")).andExpect(status().isBadRequest()).andExpect(jsonPath("$.codigo").value("VALIDACAO_INVALIDA"));
        verifyNoInteractions(setores);
    }
    @Test
    void shouldRejectMissingInvalidOrMultipleKeysAndMalformedOrUnknownBodies() throws Exception {
        for (var value : List.of("invalid","1-1-1-1-1", key+","+key)) {
            mvc.perform(admin(post("/api/v1/setores")).header("Idempotency-Key",value).contentType("application/json").content(SECTOR)).andExpect(status().isBadRequest());
        }
        mvc.perform(admin(post("/api/v1/setores")).contentType("application/json").content(SECTOR)).andExpect(status().isBadRequest());
        mvc.perform(admin(post("/api/v1/setores")).header("Idempotency-Key",key,key).contentType("application/json").content(SECTOR)).andExpect(status().isBadRequest());
        for (var body : List.of("{", "{}", SECTOR.replace("Tecnologia",""), SECTOR.substring(0,SECTOR.length()-1)+",\"id\":\""+id+"\"}")) {
            mvc.perform(admin(post("/api/v1/setores")).header("Idempotency-Key",key).contentType("application/json").content(body))
                    .andExpect(status().isBadRequest()).andExpect(jsonPath("$.codigo").value("VALIDACAO_INVALIDA"));
        }
        for (var field : List.of("papel","versao","atorId")) {
            var original = pessoaJson(false);
            mvc.perform(admin(post("/api/v1/gerentes")).header("Idempotency-Key",key).contentType("application/json")
                    .content(original.substring(0,original.length()-1)+",\""+field+"\":\"nao-editavel\"}"))
                    .andExpect(status().isBadRequest());
        }
        verifyNoInteractions(comandos);
    }
    @ParameterizedTest
    @CsvSource({"page,-1","page,1.0","page,2147483648","page,2147483647","size,0","size,101","sort,'cpf,asc'","situacao,OUTRA"})
    void shouldRejectInvalidQueryInsteadOfCoercingIt(String parameter, String value) throws Exception {
        mvc.perform(admin(get("/api/v1/setores").param(parameter,value))).andExpect(status().isBadRequest());
        verifyNoInteractions(setores);
    }
    @Test
    void shouldRejectDuplicateUnknownOrOversizedFiltersAndInvalidUuid() throws Exception {
        mvc.perform(admin(get("/api/v1/setores").param("page","1","2"))).andExpect(status().isBadRequest());
        mvc.perform(admin(get("/api/v1/setores").param("nome","a","b"))).andExpect(status().isBadRequest());
        mvc.perform(admin(get("/api/v1/setores").param("nome","N".repeat(151)))).andExpect(status().isBadRequest());
        mvc.perform(admin(get("/api/v1/gerentes").param("cpf","52998224725"))).andExpect(status().isBadRequest());
        mvc.perform(admin(get("/api/v1/gerentes").param("setorId","not-uuid"))).andExpect(status().isBadRequest());
        mvc.perform(admin(get("/api/v1/setores/not-uuid"))).andExpect(status().isBadRequest());
        mvc.perform(admin(get("/api/v1/setores/"+id)).accept("text/html")).andExpect(status().isNotAcceptable());
        mvc.perform(admin(post("/api/v1/setores")).header("Idempotency-Key",key).contentType("text/plain").content(SECTOR))
                .andExpect(status().isUnsupportedMediaType()).andExpect(jsonPath("$.codigo").value("MIDIA_NAO_SUPORTADA"));
        mvc.perform(admin(delete("/api/v1/setores/"+id))).andExpect(status().isMethodNotAllowed())
                .andExpect(header().string("Allow",org.hamcrest.Matchers.containsString("GET")));
    }
    @ParameterizedTest
    @CsvSource({"cpf,11111111111","cpf,529..982247-25","emailCorporativo,pessoa@empresa..example.com","matricula,?","telefone,123"})
    void shouldApplyPersonBeanValidationBeforeCallingApplication(String field, String value) throws Exception {
        var mapper = tools.jackson.databind.json.JsonMapper.builder().build();
        var body = (tools.jackson.databind.node.ObjectNode) mapper.readTree(pessoaJson(false));
        body.put(field,value);
        mvc.perform(admin(post("/api/v1/gerentes")).header("Idempotency-Key",key).contentType("application/json").content(body.toString()))
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.codigo").value("VALIDACAO_INVALIDA"));
        verifyNoInteractions(comandos);
    }

    @Test
    void shouldEnforceOnlyTheIsolatedPolicyAndValidateActorPrincipal() throws Exception {
        mvc.perform(get("/api/v1/setores")).andExpect(status().isUnauthorized());
        mvc.perform(get("/api/v1/setores").with(user(actor.toString()).roles("COLABORADOR"))).andExpect(status().isForbidden());
        mvc.perform(post("/api/v1/setores").with(user("not-a-uuid").roles("GERENTE")).with(csrf().asHeader())
                .header("Idempotency-Key",key).contentType("application/json").content(SECTOR)).andExpect(status().isUnauthorized());
        mvc.perform(get("/api/v1/gerentes/"+id).with(user("not-a-uuid").roles("GERENTE"))).andExpect(status().isUnauthorized());
        verifyNoInteractions(comandos,setores,pessoas);
    }
    @ParameterizedTest
    @MethodSource("domainErrors")
    void shouldMapDomainFailuresWithoutChangingFrameworkSemantics(RuntimeException failure, int code, String businessCode) throws Exception {
        when(setores.buscarPorId(id)).thenThrow(failure);
        var result = mvc.perform(admin(get("/api/v1/setores/"+id))).andExpect(status().is(code))
                .andExpect(content().contentTypeCompatibleWith("application/problem+json")).andExpect(jsonPath("$.codigo").value(businessCode)).andReturn();
        assertThat(ContratoRest.validarCorpo("ProblemDetail",result.getResponse().getContentAsString())).isEmpty();
    }
    @Test
    void shouldPreserveRoleMismatchAsNotFoundAndOmitUnsupportedPersonMutations() throws Exception {
        when(pessoas.buscarColaboradorPorId(id)).thenThrow(new PessoaNaoEncontradaException());
        mvc.perform(admin(get("/api/v1/colaboradores/"+id))).andExpect(status().isNotFound())
                .andExpect(jsonPath("$.codigo").value("RECURSO_NAO_ENCONTRADO"));
        mvc.perform(admin(put("/api/v1/gerentes/"+id)).contentType("application/json").content(pessoaJson(false)))
                .andExpect(status().isMethodNotAllowed());
        verifyNoInteractions(comandos);
    }
    @Test
    void shouldNotExposeSensitiveExceptionMessagesInErrorsOrApplicationLogs() throws Exception {
        var secret = "SQL cpf=52998224725 email=privado@empresa.example.com token=segredo-ficticio";
        var root = ((ch.qos.logback.classic.LoggerContext) org.slf4j.LoggerFactory.getILoggerFactory()).getLogger(org.slf4j.Logger.ROOT_LOGGER_NAME);
        var captured = new ch.qos.logback.core.read.ListAppender<ch.qos.logback.classic.spi.ILoggingEvent>();
        captured.setContext(root.getLoggerContext());captured.start();root.addAppender(captured);
        try {
            when(pessoas.buscarGerentePorId(id)).thenThrow(new IllegalStateException(secret));
            var result = mvc.perform(admin(get("/api/v1/gerentes/"+id).queryParam("token","query-secreta")))
                    .andExpect(status().isInternalServerError()).andExpect(jsonPath("$.codigo").value("ERRO_INTERNO"))
                    .andExpect(jsonPath("$.instance").value("/api/v1/gerentes/"+id)).andReturn();
            assertThat(result.getResponse().getContentAsString()).doesNotContain("52998224725","privado@empresa.example.com","segredo-ficticio","query-secreta","SQL");
            var logs = captured.list.stream().map(event -> event.getFormattedMessage()
                    + (event.getThrowableProxy()==null ? "" : ch.qos.logback.classic.spi.ThrowableProxyUtil.asString(event.getThrowableProxy())))
                    .collect(java.util.stream.Collectors.joining("\n"));
            assertThat(logs).contains("Falha interna").doesNotContain(secret,"52998224725","privado@empresa.example.com","segredo-ficticio");
        } finally { root.detachAppender(captured);captured.stop(); }
    }
    @Test
    void shouldGenerateAndCompareOpenApiFromActualControllersWithoutLoadingNormativeAsGeneration() throws Exception {
        var result = mvc.perform(get("/v3/api-docs")).andExpect(status().isOk()).andReturn();
        var mapper = tools.jackson.databind.json.JsonMapper.builder().build();
        var generated = mapper.readTree(result.getResponse().getContentAsString());
        var normative = ContratoRest.carregar();
        java.nio.file.Files.createDirectories(java.nio.file.Path.of("target/contracts"));
        java.nio.file.Files.writeString(java.nio.file.Path.of("target/contracts/colaborador-v1.generated.json"),result.getResponse().getContentAsString());
        assertThat(generated.path("openapi").asText()).startsWith("3.1.");
        assertThat(generated.path("paths").propertyNames()).containsExactlyInAnyOrderElementsOf(normative.path("paths").propertyNames());
        assertThat(generated.at("/components/securitySchemes/bearerAuth/scheme").asText()).isEqualTo("bearer");
        for (var path : normative.path("paths").properties()) {
            var actualPath = generated.path("paths").path(path.getKey());
            assertThat(actualPath.propertyNames()).containsExactlyInAnyOrderElementsOf(path.getValue().propertyNames());
            for (var entry : path.getValue().properties()) {
                var actual = actualPath.path(entry.getKey());
                assertThat(actual.path("security").get(0).has("bearerAuth")).isTrue();
                var status = entry.getKey().equals("post") ? "201" : "200";
                for (var expectedStatus : entry.getValue().path("responses").propertyNames()) {
                    assertThat(actual.path("responses").has(expectedStatus)).as(path.getKey()+" "+expectedStatus).isTrue();
                }
                for (var header : entry.getValue().path("responses").path(status).path("headers").propertyNames()) {
                    assertThat(actual.path("responses").path(status).path("headers").has(header)).isTrue();
                }
                var expectedSchema = resolve(normative,entry.getValue().path("responses").path(status).path("content").path("application/json").path("schema"));
                var actualSchema = resolve(generated,actual.path("responses").path(status).path("content").path("application/json").path("schema"));
                assertThat(actualSchema.path("properties").propertyNames()).containsExactlyInAnyOrderElementsOf(expectedSchema.path("properties").propertyNames());
                if (entry.getValue().has("requestBody")) {
                    var expectedRef = entry.getValue().path("requestBody").path("content").path("application/json").path("schema").path("$ref").asText();
                    assertThat(actual.path("requestBody").path("required").asBoolean()).isTrue();
                    assertThat(actual.path("requestBody").path("content").path("application/json").path("schema").path("$ref").asText()).isEqualTo(expectedRef);
                    var actualInput = generated.at(expectedRef.substring(1));
                    var expectedInput = normative.at(expectedRef.substring(1));
                    assertThat(actualInput.path("properties").propertyNames()).containsExactlyInAnyOrderElementsOf(expectedInput.path("properties").propertyNames());
                    assertThat(actualInput.path("required").valueStream().map(value->value.asText()).toList())
                            .containsExactlyInAnyOrderElementsOf(expectedInput.path("required").valueStream().map(value->value.asText()).toList());
                    assertThat(actualInput.path("properties").path("nome").path("maxLength").asInt())
                            .isEqualTo(expectedInput.path("properties").path("nome").path("maxLength").asInt());
                }
                var expectedParameters = entry.getValue().path("parameters").valueStream().map(value->value.path("in").asText()+":"+value.path("name").asText()).toList();
                assertThat(actual.path("parameters").valueStream().map(value->value.path("in").asText()+":"+value.path("name").asText()).toList())
                        .containsExactlyInAnyOrderElementsOf(expectedParameters);
            }
        }
        assertThat(generated.at("/components/schemas/PessoaResumoResponse/properties").propertyNames()).doesNotContain("cpf","telefone","versaoIntegracao");
    }
    private tools.jackson.databind.JsonNode resolve(tools.jackson.databind.JsonNode document, tools.jackson.databind.JsonNode schema) {
        return schema.has("$ref") ? document.at(schema.path("$ref").asText().substring(1)) : schema;
    }
    static Stream<Arguments> domainErrors() {
        return Stream.of(Arguments.of(new org.springframework.security.access.AccessDeniedException("MOTIVO_PRIVADO_FICTICIO"),403,"ACESSO_NEGADO"),
                Arguments.of(new br.com.portalcolaborador.colaborador.outbox.EmailIncompativelException(),400,"VALIDACAO_INVALIDA"),
                Arguments.of(new br.com.portalcolaborador.colaborador.outbox.EventoInvalidoException(),500,"ERRO_INTERNO"),
                Arguments.of(new SetorNaoEncontradoException(),404,"RECURSO_NAO_ENCONTRADO"),
                Arguments.of(new PessoaNaoEncontradaException(),404,"RECURSO_NAO_ENCONTRADO"),
                Arguments.of(new SiglaDuplicadaException(),409,"SIGLA_DUPLICADA"),
                Arguments.of(new DadosPessoaDuplicadosException("CPF_DUPLICADO"),409,"CPF_DUPLICADO"),
                Arguments.of(new DadosPessoaDuplicadosException("EMAIL_DUPLICADO"),409,"EMAIL_DUPLICADO"),
                Arguments.of(new DadosPessoaDuplicadosException("MATRICULA_DUPLICADA"),409,"MATRICULA_DUPLICADA"),
                Arguments.of(new SetorInativoException(),409,"SETOR_INATIVO"),
                Arguments.of(new ChaveIdempotenciaConflitanteException(),409,"CHAVE_IDEMPOTENCIA_CONFLITANTE"),
                Arguments.of(new VersaoDesatualizadaException(),412,"VERSAO_DESATUALIZADA"),
                Arguments.of(new VersaoPessoaDesatualizadaException(),412,"VERSAO_DESATUALIZADA"),
                Arguments.of(new ConsultaSetorInvalidaException(),400,"VALIDACAO_INVALIDA"),
                Arguments.of(new ConsultaPessoaInvalidaException(),400,"VALIDACAO_INVALIDA"),
                Arguments.of(new DominioCorporativoInvalidoException(),400,"VALIDACAO_INVALIDA"));
    }
}
