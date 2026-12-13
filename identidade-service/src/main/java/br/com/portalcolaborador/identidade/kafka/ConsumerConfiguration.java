package br.com.portalcolaborador.identidade.kafka;
import org.springframework.context.annotation.*;
import org.springframework.kafka.listener.CommonErrorHandler;
import br.com.portalcolaborador.identidade.quarentena.*;
@Configuration(proxyBeanMethods=false)
public class ConsumerConfiguration {
    @Bean CommonErrorHandler kafkaErrorHandler(QuarentenaStore store,PublicadorDlt dlt,MetricasResiliencia metrics) { return new TratamentoKafka(store,dlt,metrics); }
}
