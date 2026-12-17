package br.com.portalcolaborador.http;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import br.com.portalcolaborador.colaborador.exception.GlobalExceptionHandler;
import io.swagger.v3.oas.models.*;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.media.*;
import io.swagger.v3.oas.models.parameters.Parameter;
import io.swagger.v3.oas.models.responses.ApiResponse;
import io.swagger.v3.oas.models.security.*;
import org.springdoc.core.customizers.OpenApiCustomizer;
import org.springdoc.core.configuration.SpringDocConfiguration;
import org.springdoc.core.properties.SpringDocConfigProperties;
import org.springdoc.webmvc.core.configuration.SpringDocWebMvcConfiguration;
import org.springframework.boot.autoconfigure.ImportAutoConfiguration;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.http.HttpStatus;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.servlet.HandlerExceptionResolver;

@TestConfiguration(proxyBeanMethods = false)
@EnableWebSecurity
@Import({SetorController.class, ColaboradorController.class, GerenteController.class, MeusDadosController.class, GlobalExceptionHandler.class,
        br.com.portalcolaborador.colaborador.application.AdministracaoCadastral.class,
        br.com.portalcolaborador.colaborador.application.ConsultaPropria.class,
        br.com.portalcolaborador.colaborador.jwt.ConfiguracaoMethodSecurity.class})
@ImportAutoConfiguration({SpringDocConfiguration.class, SpringDocConfigProperties.class, SpringDocWebMvcConfiguration.class})
public class HttpMvcTestConfiguration {
    @Bean
    SecurityFilterChain testPolicy(HttpSecurity http, @Qualifier("handlerExceptionResolver") HandlerExceptionResolver errors) throws Exception {
        // Política exclusivamente de teste; nenhuma validação de JWT/sessão produtiva é simulada.
        http.authorizeHttpRequests(auth -> auth.requestMatchers("/v3/api-docs/**").permitAll()
                .requestMatchers(org.springframework.http.HttpMethod.GET, "/api/v1/pessoas/me").hasAnyRole("GERENTE", "COLABORADOR")
                .anyRequest().hasRole("GERENTE"))
                .exceptionHandling(ex -> ex.authenticationEntryPoint((request,response,failure) ->
                        errors.resolveException(request,response,null,new ResponseStatusException(HttpStatus.UNAUTHORIZED)))
                    .accessDeniedHandler((request,response,failure) ->
                        errors.resolveException(request,response,null,new ResponseStatusException(HttpStatus.FORBIDDEN))));
        return http.build();
    }
    @Bean
    OpenAPI preparedApi() {
        return new OpenAPI().info(new Info().title("Portal do Colaborador").version("1.0.0"))
                .components(new Components().addSecuritySchemes("bearerAuth", new SecurityScheme()
                        .type(SecurityScheme.Type.HTTP).scheme("bearer").bearerFormat("JWT")));
    }
    @Bean
    OpenApiCustomizer transportMetadata() {
        // Independente do JSON normativo: tipos/corpos/respostas são gerados dos controllers/Records.
        return api -> {
            api.getPaths().forEach((path,item) -> item.readOperationsMap().forEach((method,operation) -> {
                if (!path.startsWith("/api/v1/")) { return; }
                operation.addSecurityItem(new SecurityRequirement().addList("bearerAuth"));
                var params = new ArrayList<Parameter>();
                if (path.contains("{id}")) { params.add(new Parameter().in("path").name("id").required(true).schema(new StringSchema().format("uuid"))); }
                if (method == PathItem.HttpMethod.POST) { params.add(header("Idempotency-Key", new StringSchema().format("uuid"))); }
                if (method == PathItem.HttpMethod.PUT || method == PathItem.HttpMethod.PATCH) {
                    params.add(header("If-Match", new StringSchema().pattern("^\"v(?:0|[1-9][0-9]*)\"$")));
                }
                if (method == PathItem.HttpMethod.GET && !path.contains("{id}") && !path.endsWith("/me")) {
                    params.add(query("page", new IntegerSchema().minimum(BigDecimal.ZERO)._default(0)));
                    params.add(query("size", new IntegerSchema().minimum(BigDecimal.ONE).maximum(BigDecimal.valueOf(100))._default(20)));
                    params.add(query("sort", new ArraySchema().items(new StringSchema())).explode(true).style(Parameter.StyleEnum.FORM)
                            .description("Repetível propriedade,asc|desc; desempate id; permitidas: " + (path.contains("setores")
                                    ? "nome,sigla,situacao,criadoEm,id" : "nome,matricula,cargo,dataAdmissao,situacao,criadoEm,id")));
                    params.add(query("nome", new StringSchema().maxLength(150)));
                    params.add(query("situacao", new StringSchema()._enum(List.of("ATIVO","INATIVO"))));
                    params.add(query(path.contains("setores") ? "sigla" : "setorId", path.contains("setores") ? new StringSchema().maxLength(150) : new StringSchema().format("uuid")));
                }
                operation.setParameters(params);
                var code = method == PathItem.HttpMethod.POST ? "201" : "200";
                var success = operation.getResponses().get(code);
                if (success != null) {
                    if (path.contains("{id}") || path.endsWith("/me") || method == PathItem.HttpMethod.POST) {
                        success.addHeaderObject("ETag", new io.swagger.v3.oas.models.headers.Header().schema(new StringSchema().pattern("^\"v(?:0|[1-9][0-9]*)\"$")));
                    }
                    if (method == PathItem.HttpMethod.POST) { success.addHeaderObject("Location", new io.swagger.v3.oas.models.headers.Header().schema(new StringSchema().format("uri-reference"))); }
                    if (!path.contains("setores")) { success.addHeaderObject("Cache-Control", new io.swagger.v3.oas.models.headers.Header().schema(new StringSchema()._const("no-store"))); }
                }
                for (var status : List.of("400","401","403","404","405","406","500")) { operation.getResponses().addApiResponse(status, problem(status)); }
                if (path.endsWith("/me")) { operation.getResponses().addApiResponse("503", problem("503")); }
                if (method != PathItem.HttpMethod.GET) {
                    for (var status : List.of("409","415")) { operation.getResponses().addApiResponse(status, problem(status)); }
                }
                if (method == PathItem.HttpMethod.PUT || method == PathItem.HttpMethod.PATCH) {
                    for (var status : List.of("412","428")) { operation.getResponses().addApiResponse(status, problem(status)); }
                }
            }));
            api.getComponents().addSchemas("ProblemDetail", new ObjectSchema()
                    .addProperty("type", new StringSchema().format("uri-reference")).addProperty("title",new StringSchema())
                    .addProperty("status",new IntegerSchema()).addProperty("detail",new StringSchema())
                    .addProperty("instance",new StringSchema().format("uri-reference")).addProperty("codigo",new StringSchema()));
            for (var dto : List.of(br.com.portalcolaborador.colaborador.setor.dto.SetorResponse.class,
                    br.com.portalcolaborador.colaborador.setor.dto.SetorResumoResponse.class,
                    br.com.portalcolaborador.colaborador.pessoa.dto.PessoaResponse.class,
                    br.com.portalcolaborador.colaborador.pessoa.dto.MeusDadosResponse.class,
                    br.com.portalcolaborador.colaborador.pessoa.dto.PessoaResumoResponse.class)) {
                var schema = api.getComponents().getSchemas().get(dto.getSimpleName());
                if (schema != null) { schema.setRequired(java.util.Arrays.stream(dto.getRecordComponents()).map(c -> c.getName()).toList()); }
            }
            for (var name : List.of("SetorCreateRequest","SetorUpdateRequest","SituacaoRequest","ColaboradorCreateRequest","GerenteCreateRequest")) {
                var schema = api.getComponents().getSchemas().get(name);
                if (schema != null) { schema.setAdditionalProperties(false); }
            }
            for (var name : List.of("SetorCreateRequest","SetorUpdateRequest","SetorResponse")) { nullable(api,name,"descricao"); }
            for (var name : List.of("ColaboradorCreateRequest","GerenteCreateRequest","PessoaResponse","MeusDadosResponse")) { nullable(api,name,"telefone"); }
            for (var name : List.of("GerenteCreateRequest","PessoaResponse","PessoaResumoResponse","MeusDadosResponse")) { nullable(api,name,"setorId"); }
            for (var name : List.of("ColaboradorCreateRequest","GerenteCreateRequest")) {
                var schema = api.getComponents().getSchemas().get(name);
                if (schema != null && schema.getProperties() != null && schema.getProperties().get("cpf") != null) {
                    ((Schema<?>)schema.getProperties().get("cpf")).setPattern("^(?:[0-9]{11}|[0-9]{3}\\.[0-9]{3}\\.[0-9]{3}-[0-9]{2})$");
                }
            }
        };
    }
    private static void nullable(OpenAPI api, String type, String field) {
        var owner = api.getComponents().getSchemas().get(type);
        if (owner != null && owner.getProperties() != null && owner.getProperties().get(field) != null) {
            var schema = (Schema<?>) owner.getProperties().get(field);
            schema.setType(null);
            schema.setTypes(java.util.Set.of("string","null"));
        }
    }
    private static Parameter header(String name, Schema<?> schema) { return new Parameter().in("header").name(name).required(true).schema(schema); }
    private static Parameter query(String name, Schema<?> schema) { return new Parameter().in("query").name(name).required(false).schema(schema); }
    private static ApiResponse problem(String status) {
        return new ApiResponse().description("ProblemDetail sanitizado " + status).content(new Content().addMediaType("application/problem+json",
                new MediaType().schema(new Schema<>().$ref("#/components/schemas/ProblemDetail"))));
    }
}
