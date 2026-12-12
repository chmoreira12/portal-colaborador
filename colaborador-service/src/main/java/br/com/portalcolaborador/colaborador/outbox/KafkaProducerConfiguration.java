package br.com.portalcolaborador.colaborador.outbox;

import org.apache.kafka.clients.producer.ProducerRecord;
import org.apache.kafka.clients.producer.RecordMetadata;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.kafka.support.ProducerListener;
import org.slf4j.LoggerFactory;

@Configuration(proxyBeanMethods = false)
public class KafkaProducerConfiguration {
    /** O listener padrão inclui chave/payload no erro; manter somente diagnóstico seguro. */
    @Bean
    ProducerListener<Object, Object> producerListener() {
        return new ProducerListener<>() {
            @Override public void onError(ProducerRecord<Object, Object> record, RecordMetadata metadata, Exception exception) {
                LoggerFactory.getLogger(KafkaProducerConfiguration.class).warn("KAFKA_ENVIO_FALHOU");
            }
        };
    }
}
