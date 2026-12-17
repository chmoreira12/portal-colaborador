package br.com.portalcolaborador.colaborador.jwt;

import java.time.Instant;
import java.util.Date;
import java.util.List;
import java.util.UUID;
import java.util.Map;
import com.github.tomakehurst.wiremock.WireMockServer;
import com.nimbusds.jose.*;
import com.nimbusds.jose.crypto.RSASSASigner;
import com.nimbusds.jose.jwk.*;
import com.nimbusds.jose.jwk.gen.RSAKeyGenerator;
import com.nimbusds.jwt.*;
import br.com.portalcolaborador.colaborador.application.AdministracaoCadastral;
import br.com.portalcolaborador.colaborador.application.ConsultaPropria;
import br.com.portalcolaborador.colaborador.contracts.ContratoRest;
import br.com.portalcolaborador.colaborador.idempotencia.ContextoComando;
import br.com.portalcolaborador.colaborador.setor.dto.SetorCreateRequest;
import br.com.portalcolaborador.colaborador.setor.entity.SituacaoSetor;
import br.com.portalcolaborador.http.SetorController;
import br.com.portalcolaborador.http.ColaboradorController;
import br.com.portalcolaborador.http.GerenteController;
import br.com.portalcolaborador.http.MeusDadosController;
import org.junit.jupiter.api.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.boot.webmvc.test.autoconfigure.MockMvcPrint;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.http.HttpMethod;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.AuthenticationCredentialsNotFoundException;
import org.springframework.security.authentication.TestingAuthenticationToken;
import org.springframework.security.authorization.AuthorizationManager;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.access.intercept.RequestAuthorizationContext;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.context.bean.override.convention.TestBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.postgresql.PostgreSQLContainer;
import tools.jackson.databind.json.JsonMapper;

import static com.github.tomakehurst.wiremock.client.WireMock.*;
import static com.github.tomakehurst.wiremock.core.WireMockConfiguration.options;
import static org.assertj.core.api.Assertions.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@ActiveProfiles("test")
@Testcontainers
@AutoConfigureMockMvc(print = MockMvcPrint.NONE)
@Import({SetorController.class, ColaboradorController.class, GerenteController.class, MeusDadosController.class})
class AdministracaoCadastralIT {
    @Container @ServiceConnection
    static final PostgreSQLContainer postgres = new PostgreSQLContainer("postgres:18.7");
    private static final UUID ATOR = UUID.randomUUID();
    private static final String SECRET = UUID.randomUUID().toString();
    private static final String SERVICE_TOKEN = UUID.randomUUID().toString();
    private static final RSAKey KEY = chave();
    private static final WireMockServer identidade = new WireMockServer(options().dynamicPort());

    static { identidade.start(); }

    @DynamicPropertySource
    static void config(DynamicPropertyRegistry properties) {
        properties.add("portal.identidade.base-url", identidade::baseUrl);
        properties.add("portal.identidade.token-url", () -> identidade.baseUrl() + "/oauth2/token");
        properties.add("portal.identidade.secret", () -> SECRET);
        properties.add("portal.jwt-usuario.jwks-uri", () -> identidade.baseUrl() + "/oauth2/jwks");
    }

    // A política candidata é real; somente sua ativação e o registro dos handlers são de teste.
    @TestBean(name = "permissoesUsuario", methodName = "politicaTeste", enforceOverride = true)
    AuthorizationManager<RequestAuthorizationContext> permissoes;

    static AuthorizationManager<RequestAuthorizationContext> politicaTeste() {
        return PoliticaAdministrativa.permissoes();
    }

    @Autowired private MockMvc mvc;
    @Autowired private JdbcTemplate jdbc;
    @Autowired private AdministracaoCadastral administracao;
    @Autowired private ConsultaPropria consultaPropria;
    @Autowired private br.com.portalcolaborador.colaborador.identidade.ValidadorSessaoInterna consulta;
    private final JsonMapper json = JsonMapper.builder().build();
    private String gerente;
    private String colaborador;

    @BeforeEach
    void preparar() throws Exception {
        br.com.portalcolaborador.colaborador.identidade.CircuitoHttpTeste.reiniciar(consulta);
        identidade.resetAll();
        identidade.stubFor(get("/oauth2/jwks").willReturn(okJson(new JWKSet(KEY.toPublicJWK()).toString())));
        identidade.stubFor(post("/oauth2/token").withBasicAuth("colaborador-service", SECRET)
                .withHeader("X-Portal-Service-Request", equalTo("1"))
                .willReturn(okJson("{\"access_token\":\"" + SERVICE_TOKEN
                        + "\",\"token_type\":\"Bearer\",\"expires_in\":300,\"scope\":\"sessoes:validar\"}")));
        sessao(true);
        gerente = token(ATOR, "GERENTE");
        colaborador = token(UUID.randomUUID(), "COLABORADOR");
    }

    @AfterEach
    void limparContexto() { SecurityContextHolder.clearContext(); }

    @AfterAll
    static void encerrar() { identidade.stop(); }

    private static RSAKey chave() {
        try { return new RSAKeyGenerator(2048).keyID("rbac-test").generate(); }
        catch (JOSEException e) { throw new IllegalStateException("FIXTURE_CRIPTOGRAFICA", e); }
    }

    private void sessao(boolean valida) {
        identidade.stubFor(post("/internal/v1/sessoes/validacao")
                .withHeader("Authorization", equalTo("Bearer " + SERVICE_TOKEN))
                .willReturn(okJson("{\"valida\":" + valida + "}")));
    }

    private static String token(UUID pessoa, String papel) throws JOSEException {
        var agora = Instant.now();
        var claims = new JWTClaimsSet.Builder().issuer("https://identity.example.com").audience("portal-api")
                .subject(pessoa.toString()).jwtID(UUID.randomUUID().toString())
                .claim("sid", UUID.randomUUID().toString()).claim("roles", List.of(papel))
                .issueTime(Date.from(agora)).expirationTime(Date.from(agora.plusSeconds(300))).build();
        var jwt = new SignedJWT(new JWSHeader.Builder(JWSAlgorithm.RS256)
                .type(new JOSEObjectType("at+jwt")).keyID(KEY.getKeyID()).build(), claims);
        jwt.sign(new RSASSASigner(KEY));
        return jwt.serialize();
    }

    private ResultActions request(HttpMethod method, String path, String bearer, String body, Map<String, String> headers)
            throws Exception {
        var request = org.springframework.test.web.servlet.request.MockMvcRequestBuilders.request(method, path);
        if (bearer != null) { request.header("Authorization", "Bearer " + bearer); }
        if (body != null) { request.contentType("application/json").content(body); }
        headers.forEach((name, value) -> request.header(name, value));
        return mvc.perform(request);
    }

    private ResultActions request(HttpMethod method, String path, String bearer) throws Exception {
        return request(method, path, bearer, null, Map.of());
    }

    private static final String SETOR = "/api/v1/setores";
    private static final String COLABORADORES = "/api/v1/colaboradores";
    private static final String GERENTES = "/api/v1/gerentes";
    private static final String MEUS_DADOS = "/api/v1/pessoas/me";
    private static final String SETOR_JSON = "{\"nome\":\"Setor RBAC\",\"sigla\":\"RBAC\",\"descricao\":null,\"situacao\":\"ATIVO\"}";

    private String id(ResultActions response) throws Exception {
        return json.readTree(response.andReturn().getResponse().getContentAsString()).path("id").asText();
    }

    private int total(String tabela) {
        return switch (tabela) {
            case "setores" -> jdbc.queryForObject("select count(*) from setores", Integer.class);
            case "pessoas" -> jdbc.queryForObject("select count(*) from pessoas", Integer.class);
            case "outbox" -> jdbc.queryForObject("select count(*) from eventos_outbox", Integer.class);
            case "idempotencia" -> jdbc.queryForObject("select count(*) from comandos_idempotentes", Integer.class);
            default -> throw new IllegalArgumentException("TABELA_TESTE");
        };
    }

    private List<Integer> estado() {
        return List.of(total("setores"), total("pessoas"), total("outbox"), total("idempotencia"));
    }

    private static String pessoa(String cpf, String email, String matricula, String setor) {
        return "{\"nome\":\"Pessoa fictícia\",\"cpf\":\"" + cpf + "\",\"emailCorporativo\":\"" + email
                + "\",\"matricula\":\"" + matricula + "\",\"cargo\":\"Cargo\",\"setorId\":" + setor
                + ",\"dataAdmissao\":\"2026-01-15\",\"telefone\":null,\"situacao\":\"ATIVO\"}";
    }

    @Test
    void deveAutorizarSomenteAsOperacoesAdministrativasPreparadas() throws Exception {
        var antes = estado();
        String chave = UUID.randomUUID().toString();
        var headers = Map.of("Idempotency-Key", chave, "X-Actor-Id", UUID.randomUUID().toString());
        String setor = id(request(HttpMethod.POST, SETOR, gerente, SETOR_JSON, headers)
                .andExpect(status().isCreated()).andExpect(header().string("ETag", "\"v0\"")));
        assertThat(id(request(HttpMethod.POST, SETOR, gerente, SETOR_JSON, headers)
                .andExpect(status().isCreated()))).isEqualTo(setor);
        assertThat(jdbc.queryForObject("select ator_id from comandos_idempotentes where chave = ?", UUID.class,
                UUID.fromString(chave))).isEqualTo(ATOR);
        request(HttpMethod.GET, SETOR, gerente).andExpect(status().isOk());
        request(HttpMethod.GET, SETOR + "/" + setor, gerente).andExpect(status().isOk());
        request(HttpMethod.PUT, SETOR + "/" + setor, gerente,
                "{\"nome\":\"Setor atualizado\",\"sigla\":\"RBAC\",\"descricao\":null}",
                Map.of("If-Match", "\"v0\"")).andExpect(status().isOk()).andExpect(header().string("ETag", "\"v1\""));

        String pessoa = id(request(HttpMethod.POST, COLABORADORES, gerente,
                pessoa("52998224725", "rbac-colaborador@empresa.example.com", "RBAC-C", "\"" + setor + "\""),
                Map.of("Idempotency-Key", UUID.randomUUID().toString()))
                .andExpect(status().isCreated()).andExpect(jsonPath("$.papel").value("COLABORADOR")));
        String gestor = id(request(HttpMethod.POST, GERENTES, gerente,
                pessoa("11144477735", "rbac-gerente@empresa.example.com", "RBAC-G", "null"),
                Map.of("Idempotency-Key", UUID.randomUUID().toString()))
                .andExpect(status().isCreated()).andExpect(jsonPath("$.papel").value("GERENTE")));
        request(HttpMethod.GET, COLABORADORES, gerente).andExpect(status().isOk());
        request(HttpMethod.GET, COLABORADORES + "/" + pessoa, gerente).andExpect(status().isOk())
                .andExpect(header().string("Cache-Control", "no-store"));
        request(HttpMethod.GET, GERENTES, gerente).andExpect(status().isOk());
        request(HttpMethod.GET, GERENTES + "/" + gestor, gerente).andExpect(status().isOk());
        request(HttpMethod.GET, GERENTES + "/" + pessoa, gerente).andExpect(status().isNotFound());
        request(HttpMethod.PATCH, SETOR + "/" + setor + "/situacao", gerente, "{\"situacao\":\"INATIVO\"}",
                Map.of("If-Match", "\"v1\"")).andExpect(status().isOk()).andExpect(header().string("ETag", "\"v2\""));

        for (String base : List.of(COLABORADORES + "/" + pessoa, GERENTES + "/" + gestor, GERENTES + "/me")) {
            request(HttpMethod.PUT, base, gerente).andExpect(status().isForbidden());
            request(HttpMethod.PATCH, base + "/situacao", gerente).andExpect(status().isForbidden());
        }
        request(HttpMethod.DELETE, SETOR + "/" + setor, gerente).andExpect(status().isForbidden());
        request(HttpMethod.GET, MEUS_DADOS, gerente).andExpect(status().isNotFound());
        request(HttpMethod.GET, "/api/v1/operacoes/" + UUID.randomUUID(), gerente).andExpect(status().isForbidden());
        assertThat(estado()).containsExactly(antes.get(0) + 1, antes.get(1) + 2, antes.get(2) + 2, antes.get(3) + 3);
    }

    @Test
    void deveNegarTodaMatrizAdministrativaAoColaboradorEAusenciaDeToken() throws Exception {
        var antes = estado();
        String id = UUID.randomUUID().toString();
        for (String base : List.of(SETOR, COLABORADORES, GERENTES)) {
            negar(HttpMethod.GET, base);
            negar(HttpMethod.GET, base + "/" + id);
            negar(HttpMethod.POST, base);
        }
        negar(HttpMethod.PUT, SETOR + "/" + id);
        negar(HttpMethod.PATCH, SETOR + "/" + id + "/situacao");
        assertThat(estado()).isEqualTo(antes);
    }

    private void negar(HttpMethod method, String path) throws Exception {
        request(method, path, colaborador).andExpect(status().isForbidden())
                .andExpect(jsonPath("$.codigo").value("ACESSO_NEGADO"));
        request(method, path, null).andExpect(status().isUnauthorized())
                .andExpect(header().string("WWW-Authenticate", "Bearer"));
    }

    @Test
    void deveConsultarSessaoAntesDeCadaComandoERejeitarRevogacao() throws Exception {
        var antes = estado();
        request(HttpMethod.GET, SETOR, gerente).andExpect(status().isOk());
        sessao(false);
        request(HttpMethod.POST, SETOR, gerente, SETOR_JSON, Map.of("Idempotency-Key", UUID.randomUUID().toString()))
                .andExpect(status().isUnauthorized());
        identidade.verify(2, postRequestedFor(urlEqualTo("/internal/v1/sessoes/validacao")));
        assertThat(estado()).isEqualTo(antes);
    }

    @Test
    void deveImpedirChamadaDiretaSemPapelOuComAtorForjado() {
        var antes = estado();
        var entrada = new SetorCreateRequest("Tentativa", "NEGADO", null, SituacaoSetor.ATIVO);
        var contexto = new ContextoComando(ATOR, UUID.randomUUID());
        assertThatThrownBy(() -> administracao.cadastrarSetor(contexto, entrada))
                .isInstanceOf(AuthenticationCredentialsNotFoundException.class);
        SecurityContextHolder.getContext().setAuthentication(new TestingAuthenticationToken(ATOR.toString(), null, "ROLE_COLABORADOR"));
        assertThatThrownBy(() -> administracao.cadastrarSetor(contexto, entrada)).isInstanceOf(AccessDeniedException.class);
        SecurityContextHolder.getContext().setAuthentication(new TestingAuthenticationToken(ATOR.toString(), null, "SCOPE_sessoes:validar"));
        assertThatThrownBy(() -> administracao.buscarSetor(UUID.randomUUID())).isInstanceOf(AccessDeniedException.class);
        SecurityContextHolder.getContext().setAuthentication(new TestingAuthenticationToken(ATOR.toString(), null, "ROLE_GERENTE"));
        assertThatThrownBy(() -> administracao.cadastrarSetor(new ContextoComando(UUID.randomUUID(), UUID.randomUUID()), entrada))
                .isInstanceOf(AccessDeniedException.class);
        assertThat(estado()).isEqualTo(antes);
    }

    @Test
    void deveConsultarSomenteOTitularIndependentementeDeHeadersEParametros() throws Exception {
        String setor = id(request(HttpMethod.POST, SETOR, gerente,
                "{\"nome\":\"Setor titularidade\",\"sigla\":\"OWN\",\"descricao\":null,\"situacao\":\"ATIVO\"}",
                Map.of("Idempotency-Key", UUID.randomUUID().toString())).andExpect(status().isCreated()));
        UUID primeiro = cadastrarTitular(COLABORADORES, "12345678909", "own-a", "\"" + setor + "\"");
        UUID segundo = cadastrarTitular(COLABORADORES, "93541134780", "own-b", "\"" + setor + "\"");
        UUID gestor = cadastrarTitular(GERENTES, "39053344705", "own-g", "null");
        var antes = estado();
        String jwtPrimeiro = token(primeiro, "COLABORADOR");
        String jwtSegundo = token(segundo, "COLABORADOR");
        String jwtGestor = token(gestor, "GERENTE");

        conferirTitular(primeiro, "COLABORADOR", jwtPrimeiro, Map.of("X-Actor-Id", segundo.toString(),
                "X-Pessoa-Id", segundo.toString(), "X-Role", "GERENTE"));
        conferirTitular(segundo, "COLABORADOR", jwtSegundo, Map.of());
        conferirTitular(gestor, "GERENTE", jwtGestor, Map.of("X-Pessoa-Id", primeiro.toString()));

        request(HttpMethod.GET, MEUS_DADOS + "?id=" + segundo, jwtPrimeiro)
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.codigo").value("VALIDACAO_INVALIDA"));
        request(HttpMethod.GET, MEUS_DADOS + "?pessoaId=" + segundo, jwtPrimeiro)
                .andExpect(status().isBadRequest());
        for (String alvo : List.of(segundo.toString(), UUID.randomUUID().toString())) {
            request(HttpMethod.GET, COLABORADORES + "/" + alvo, jwtPrimeiro).andExpect(status().isForbidden());
        }
        request(HttpMethod.GET, MEUS_DADOS + "/" + segundo, jwtPrimeiro).andExpect(status().isForbidden());
        request(HttpMethod.PUT, MEUS_DADOS, jwtPrimeiro).andExpect(status().isForbidden());
        request(HttpMethod.GET, MEUS_DADOS, token(primeiro, "GERENTE")).andExpect(status().isNotFound());
        request(HttpMethod.GET, MEUS_DADOS, token(UUID.randomUUID(), "COLABORADOR")).andExpect(status().isNotFound());
        request(HttpMethod.GET, MEUS_DADOS, null).andExpect(status().isUnauthorized());
        request(HttpMethod.GET, MEUS_DADOS, "invalido").andExpect(status().isUnauthorized());

        sessao(false);
        request(HttpMethod.GET, MEUS_DADOS, jwtPrimeiro).andExpect(status().isUnauthorized());
        assertThat(estado()).isEqualTo(antes);
    }

    @Test
    void deveNegarTitularInativoMesmoComRespostaRemotaPositiva() throws Exception {
        String corpo = pessoa("86288366757", "own-inativo@empresa.example.com", "OWN-I", "null")
                .replace("ATIVO", "INATIVO");
        UUID inativo = UUID.fromString(id(request(HttpMethod.POST, GERENTES, gerente, corpo,
                Map.of("Idempotency-Key", UUID.randomUUID().toString())).andExpect(status().isCreated())));
        request(HttpMethod.GET, MEUS_DADOS, token(inativo, "GERENTE")).andExpect(status().isForbidden())
                .andExpect(jsonPath("$.codigo").value("ACESSO_NEGADO"));
    }

    @Test
    void deveNegarConsultaPropriaDiretaSemIdentidadeJwt() {
        assertThatThrownBy(consultaPropria::consultar).isInstanceOf(AuthenticationCredentialsNotFoundException.class);
        SecurityContextHolder.getContext().setAuthentication(new TestingAuthenticationToken(ATOR.toString(), null, "SCOPE_sessoes:validar"));
        assertThatThrownBy(consultaPropria::consultar).isInstanceOf(AccessDeniedException.class);
        SecurityContextHolder.getContext().setAuthentication(new TestingAuthenticationToken(ATOR.toString(), null, "ROLE_COLABORADOR"));
        assertThatThrownBy(consultaPropria::consultar).isInstanceOf(AccessDeniedException.class);
    }

    private UUID cadastrarTitular(String rota, String cpf, String nome, String setor) throws Exception {
        return UUID.fromString(id(request(HttpMethod.POST, rota, gerente,
                pessoa(cpf, nome + "@empresa.example.com", nome.toUpperCase(java.util.Locale.ROOT), setor),
                Map.of("Idempotency-Key", UUID.randomUUID().toString())).andExpect(status().isCreated())));
    }

    private void conferirTitular(UUID esperado, String papel, String jwt, Map<String, String> headers) throws Exception {
        var resultado = request(HttpMethod.GET, MEUS_DADOS, jwt, null, headers)
                .andExpect(status().isOk())
                .andExpect(header().string("Cache-Control", "no-store"))
                .andExpect(header().string("ETag", "\"v0\""))
                .andExpect(jsonPath("$.id").value(esperado.toString()))
                .andExpect(jsonPath("$.papel").value(papel)).andReturn();
        assertThat(ContratoRest.validarCorpo("MeusDadosResponse", resultado.getResponse().getContentAsString())).isEmpty();
    }
}
