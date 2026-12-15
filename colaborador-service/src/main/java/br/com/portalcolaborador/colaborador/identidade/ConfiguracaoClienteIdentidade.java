package br.com.portalcolaborador.colaborador.identidade;
import org.springframework.context.annotation.*;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
@Configuration(proxyBeanMethods=false) @Profile("!bootstrap")
@EnableConfigurationProperties(IdentidadeProperties.class)
public class ConfiguracaoClienteIdentidade {
    @Bean ClienteIdentidade clienteIdentidade(IdentidadeProperties config,org.springframework.core.env.Environment environment,io.micrometer.core.instrument.MeterRegistry metrics) {
        config.validar(environment);return new ClienteIdentidade(config,java.time.Clock.systemUTC(),metrics);
    }
}
