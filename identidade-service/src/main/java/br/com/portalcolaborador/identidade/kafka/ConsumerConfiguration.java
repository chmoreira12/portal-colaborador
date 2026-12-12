package br.com.portalcolaborador.identidade.kafka;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.kafka.listener.CommonErrorHandler;
import org.springframework.kafka.listener.CommonContainerStoppingErrorHandler;
@Configuration(proxyBeanMethods=false)
public class ConsumerConfiguration {
    @Bean CommonErrorHandler kafkaErrorHandler() { return new CommonContainerStoppingErrorHandler(); }
}
