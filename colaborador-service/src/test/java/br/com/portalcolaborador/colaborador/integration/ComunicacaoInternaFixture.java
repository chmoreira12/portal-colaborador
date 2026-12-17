package br.com.portalcolaborador.colaborador.integration;
import java.nio.file.*;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import br.com.portalcolaborador.colaborador.application.ConsultaPropria;
import br.com.portalcolaborador.colaborador.pessoa.entity.PapelPessoa;
import br.com.portalcolaborador.security.common.AutenticacaoJwtUsuario;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.server.resource.authentication.BearerTokenAuthenticationToken;
import java.time.Duration;
import java.util.concurrent.TimeUnit;
import br.com.portalcolaborador.colaborador.ColaboradorServiceApplication;
import br.com.portalcolaborador.colaborador.identidade.*;
import org.springframework.boot.WebApplicationType;
import org.springframework.boot.builder.SpringApplicationBuilder;
/** Launcher restrito ao harness: cadeias HTTP produtivas, sem registrar handlers de negócio. */
public final class ComunicacaoInternaFixture {
    private ComunicacaoInternaFixture() { }
    public static void main(String[] args) {
        try(var context=new SpringApplicationBuilder(ColaboradorServiceApplication.class).web(WebApplicationType.SERVLET).profiles("dev")
                .properties("portal.outbox.scheduling-enabled=false").run()) {
            var dir=Path.of(System.getenv("PORTAL_TEST_COMUNICACAO_DIR"));esperar(dir,"ready");
            var request=new tools.jackson.databind.json.JsonMapper().readValue(Files.readString(dir.resolve("request.json")),ValidacaoSessao.Entrada.class);
            var service=context.getBean(ValidadorSessaoInterna.class);var metrics=context.getBean(io.micrometer.core.instrument.MeterRegistry.class);
            String token = Files.readString(dir.resolve("access.jwt"));
            String cadastro = "http://127.0.0.1:" + context.getEnvironment().getRequiredProperty("local.server.port");
            String identidade = System.getenv("IDENTIDADE_BASE_URL");
            if(!service.validar(request) || !service.validar(request)){throw new IllegalStateException("SESSAO_VALIDA_ESPERADA");}
            if(metrics.get("portal.identidade.tokens").tag("resultado","emitido").counter().count()!=1){throw new IllegalStateException("TOKEN_NAO_REUTILIZADO");}
            // O token veio do emissor real; o mesmo provider da cadeia HTTP consulta a identidade real.
            var autenticacao = context.getBean(AutenticacaoJwtUsuario.class)
                    .authenticate(new BearerTokenAuthenticationToken(token));
            if (!autenticacao.isAuthenticated() || !request.pessoaId().toString().equals(autenticacao.getName())) {
                throw new IllegalStateException("PRINCIPAL_DISTRIBUIDO_INVALIDO");
            }
            try {
                SecurityContextHolder.getContext().setAuthentication(autenticacao);
                var dados = context.getBean(ConsultaPropria.class).consultar();
                if (!request.pessoaId().equals(dados.id()) || dados.papel() != PapelPessoa.GERENTE) {
                    throw new IllegalStateException("TITULAR_DISTRIBUIDO_INVALIDO");
                }
            } finally {
                SecurityContextHolder.clearContext();
            }
            try (var http = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(3)).build()) {
                for (String base : java.util.List.of(cadastro, identidade)) {
                    verificarHttp(http, base, null, 401, "AUTENTICACAO_INVALIDA");
                    verificarHttp(http, base, "invalido", 401, "AUTENTICACAO_INVALIDA");
                    verificarHttp(http, base, token, 403, "ACESSO_NEGADO");
                }
                sinal(dir,"valid");
                esperar(dir,"revoked");
                if(service.validar(request)){throw new IllegalStateException("REVOGACAO_NAO_OBSERVADA");}
                for (String base : java.util.List.of(cadastro, identidade)) {
                    verificarHttp(http, base, token, 401, "AUTENTICACAO_INVALIDA");
                }
                sinal(dir,"invalid");
                esperar(dir,"blocked");
                rejeitar(()->service.validar(request));
                verificarHttp(http, cadastro, token, 503, "SERVICO_INDISPONIVEL");
                sinal(dir,"rejected");
            }
            esperar(dir,"enabled");if(service.validar(request)){throw new IllegalStateException("SESSAO_REVOGADA_REATIVADA");}sinal(dir,"reauthorized");
            esperar(dir,"offline");rejeitar(()->service.validar(request));sinal(dir,"unavailable");
            esperar(dir,"online");if(service.validar(request)){throw new IllegalStateException("FALLBACK_INDEVIDO");}sinal(dir,"recovered");
            System.out.println("CLIENT_CREDENTIALS_SESSAO_FAIL_CLOSED_TESTE=true");
            System.out.println("RESOURCE_SERVER_TITULARIDADE_DISTRIBUIDA_TESTE=true");
        }catch(Exception failure){System.err.println("COMUNICACAO_CADASTRAL_TESTE_FALHOU tipo="+failure.getClass().getSimpleName());System.exit(2);}
    }
    private static void verificarHttp(HttpClient http, String base, String token, int status, String codigo) throws Exception {
        var builder = HttpRequest.newBuilder(URI.create(base + "/api/v1/pessoas/me"))
                .timeout(Duration.ofSeconds(5)).GET();
        if (token != null) {
            builder.header("Authorization", "Bearer " + token);
        }
        var response = http.send(builder.build(), HttpResponse.BodyHandlers.ofString());
        var body = new tools.jackson.databind.json.JsonMapper().readTree(response.body());
        if (response.statusCode() != status || !codigo.equals(body.path("codigo").asText())
                || response.headers().firstValue("Cache-Control").filter("no-store"::equals).isEmpty()
                || (status == 401 && response.headers().firstValue("WWW-Authenticate").filter("Bearer"::equals).isEmpty())) {
            throw new IllegalStateException("CONTRATO_HTTP_DISTRIBUIDO_INVALIDO");
        }
    }

    private static void rejeitar(Runnable action){try{action.run();}catch(IdentidadeIndisponivelException expected){return;}throw new IllegalStateException("INDISPONIBILIDADE_ESPERADA");}
    private static void sinal(Path dir,String name)throws java.io.IOException{Files.writeString(dir.resolve(name),"ok");}
    private static void esperar(Path dir,String name)throws Exception {
        long deadline=System.nanoTime()+Duration.ofSeconds(120).toNanos();
        try(var watch=FileSystems.getDefault().newWatchService()){
            dir.register(watch,StandardWatchEventKinds.ENTRY_CREATE);
            while(!Files.exists(dir.resolve(name))){long remaining=deadline-System.nanoTime();if(remaining<=0){throw new IllegalStateException("PRAZO_COMUNICACAO_TESTE");}var key=watch.poll(remaining,TimeUnit.NANOSECONDS);if(key!=null){key.pollEvents();key.reset();}}
        }
    }
}
