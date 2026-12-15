package br.com.portalcolaborador.colaborador.integration;
import java.nio.file.*;
import java.time.Duration;
import java.util.concurrent.TimeUnit;
import br.com.portalcolaborador.colaborador.ColaboradorServiceApplication;
import br.com.portalcolaborador.colaborador.identidade.*;
import org.springframework.boot.WebApplicationType;
import org.springframework.boot.builder.SpringApplicationBuilder;
/** Launcher restrito ao harness, sem endpoint e ausente do artefato produtivo. */
public final class ComunicacaoInternaFixture {
    private ComunicacaoInternaFixture() { }
    public static void main(String[] args) {
        try(var context=new SpringApplicationBuilder(ColaboradorServiceApplication.class).web(WebApplicationType.NONE).profiles("dev")
                .properties("portal.outbox.scheduling-enabled=false").run()) {
            var dir=Path.of(System.getenv("PORTAL_TEST_COMUNICACAO_DIR"));esperar(dir,"ready");
            var request=new tools.jackson.databind.json.JsonMapper().readValue(Files.readString(dir.resolve("request.json")),ValidacaoSessao.Entrada.class);
            var service=context.getBean(ValidadorSessaoInterna.class);var metrics=context.getBean(io.micrometer.core.instrument.MeterRegistry.class);
            if(!service.validar(request) || !service.validar(request)){throw new IllegalStateException("SESSAO_VALIDA_ESPERADA");}
            if(metrics.get("portal.identidade.tokens").tag("resultado","emitido").counter().count()!=1){throw new IllegalStateException("TOKEN_NAO_REUTILIZADO");}
            sinal(dir,"valid");esperar(dir,"revoked");if(service.validar(request)){throw new IllegalStateException("REVOGACAO_NAO_OBSERVADA");}sinal(dir,"invalid");
            esperar(dir,"blocked");rejeitar(()->service.validar(request));sinal(dir,"rejected");
            esperar(dir,"enabled");if(service.validar(request)){throw new IllegalStateException("SESSAO_REVOGADA_REATIVADA");}sinal(dir,"reauthorized");
            esperar(dir,"offline");rejeitar(()->service.validar(request));sinal(dir,"unavailable");
            esperar(dir,"online");if(service.validar(request)){throw new IllegalStateException("FALLBACK_INDEVIDO");}sinal(dir,"recovered");
            System.out.println("CLIENT_CREDENTIALS_SESSAO_FAIL_CLOSED_TESTE=true");
        }catch(Exception failure){System.err.println("COMUNICACAO_CADASTRAL_TESTE_FALHOU tipo="+failure.getClass().getSimpleName());System.exit(2);}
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
