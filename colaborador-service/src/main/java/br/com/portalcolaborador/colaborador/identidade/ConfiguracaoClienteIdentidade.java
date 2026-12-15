package br.com.portalcolaborador.colaborador.identidade;
import org.springframework.context.annotation.*;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
@Configuration(proxyBeanMethods=false) @Profile("!bootstrap")
@EnableConfigurationProperties({IdentidadeProperties.class,ResilienciaIdentidadeProperties.class})
public class ConfiguracaoClienteIdentidade {
    @Bean ClienteIdentidade clienteIdentidade(IdentidadeProperties config,org.springframework.core.env.Environment environment,io.micrometer.core.instrument.MeterRegistry metrics,org.springframework.web.client.RestClient.Builder builder) {
        config.validar(environment);return new ClienteIdentidade(config,java.time.Clock.systemUTC(),metrics,builder);
    }
    @Bean ValidadorSessaoInterna validadorSessaoInterna(ClienteIdentidade client,IdentidadeProperties config,ResilienciaIdentidadeProperties policy,io.micrometer.core.instrument.MeterRegistry metrics) {
        return new ValidadorSessaoInterna(client,config,policy,metrics);
    }
}
