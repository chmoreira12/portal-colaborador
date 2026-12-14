package br.com.portalcolaborador.colaborador.bootstrap;

import java.nio.file.Path;
import org.springframework.boot.*;
import org.springframework.context.annotation.Profile;
import org.springframework.core.env.Environment;
import org.springframework.stereotype.Component;

@Component
@Profile("bootstrap")
public class BootstrapRunner implements ApplicationRunner, ExitCodeGenerator {
    private final Environment environment;
    private final LeitorBootstrap leitor;
    private final ServicoBootstrap servico;
    private int exitCode = 2;
    public BootstrapRunner(Environment environment, LeitorBootstrap leitor, ServicoBootstrap servico) {
        this.environment = environment; this.leitor = leitor; this.servico = servico;
    }
    @Override public void run(ApplicationArguments args) {
        var log = org.slf4j.LoggerFactory.getLogger(BootstrapRunner.class);
        try {
            if (!args.getNonOptionArgs().isEmpty()) { throw new BootstrapRejeitadoException(BootstrapRejeitadoException.Codigo.CONFIGURACAO_INVALIDA); }
            var pedido = leitor.ler(Path.of(environment.getRequiredProperty("BOOTSTRAP_CONFIG_FILE")),
                Path.of(environment.getRequiredProperty("BOOTSTRAP_KEY_FILE")), environment.getRequiredProperty("BOOTSTRAP_KEY_VERSION"));
            var resultado = servico.executar(pedido);
            exitCode = 0;
            log.info("BOOTSTRAP_{}", resultado.estado());
        } catch (RuntimeException ex) {
            var codigo = ex instanceof BootstrapRejeitadoException rejeitada ? rejeitada.codigo().name() : "CONFIGURACAO_INVALIDA";
            log.warn("BOOTSTRAP_REJEITADO codigo={}", codigo);
        }
    }
    @Override public int getExitCode() { return exitCode; }
}
