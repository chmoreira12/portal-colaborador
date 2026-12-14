package br.com.portalcolaborador.colaborador.bootstrap;

import java.nio.file.Path;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.boot.DefaultApplicationArguments;
import org.springframework.boot.test.system.*;
import org.springframework.core.env.Environment;
import static org.mockito.Mockito.*;
import static org.assertj.core.api.Assertions.*;

@ExtendWith(OutputCaptureExtension.class)
class BootstrapRunnerTest {
    @Test void shouldReturnZeroOnlyAfterCommittedServiceReturnsSuccessOrReplay() {
        for(var state:ResultadoBootstrap.Estado.values()) {
            var env=environment();var reader=mock(LeitorBootstrap.class);var service=mock(ServicoBootstrap.class);var request=mock(PedidoBootstrap.class);
            when(reader.ler(Path.of("entrada"),Path.of("chave"),"v1")).thenReturn(request);
            when(service.executar(request)).thenReturn(new ResultadoBootstrap(state,UUID.randomUUID(),UUID.randomUUID(),UUID.randomUUID()));
            var runner=new BootstrapRunner(env,reader,service);assertThat(runner.getExitCode()).isEqualTo(2);
            runner.run(new DefaultApplicationArguments());assertThat(runner.getExitCode()).isZero();verify(service).executar(request);
        }
    }
    @Test void shouldSanitizeParsingFailureAndKeepNonzeroExit(CapturedOutput logs) {
        var reader=mock(LeitorBootstrap.class);var service=mock(ServicoBootstrap.class);
        when(reader.ler(any(),any(),any())).thenThrow(new IllegalArgumentException("conteudo-pessoal-nao-publicavel"));
        var runner=new BootstrapRunner(environment(),reader,service);runner.run(new DefaultApplicationArguments());
        assertThat(runner.getExitCode()).isEqualTo(2);verifyNoInteractions(service);
        assertThat(logs.getAll()).contains("CONFIGURACAO_INVALIDA").doesNotContain("conteudo-pessoal-nao-publicavel");
    }
    @Test void shouldRejectPositionalArgumentsBeforeReadingProtectedFiles() {
        var reader=mock(LeitorBootstrap.class);var service=mock(ServicoBootstrap.class);var env=mock(Environment.class);
        var runner=new BootstrapRunner(env,reader,service);runner.run(new DefaultApplicationArguments("argumento-proibido"));
        assertThat(runner.getExitCode()).isEqualTo(2);verifyNoInteractions(reader,service,env);
    }
    private Environment environment() {
        var env=mock(Environment.class);when(env.getRequiredProperty("BOOTSTRAP_CONFIG_FILE")).thenReturn("entrada");
        when(env.getRequiredProperty("BOOTSTRAP_KEY_FILE")).thenReturn("chave");when(env.getRequiredProperty("BOOTSTRAP_KEY_VERSION")).thenReturn("v1");return env;
    }
}
