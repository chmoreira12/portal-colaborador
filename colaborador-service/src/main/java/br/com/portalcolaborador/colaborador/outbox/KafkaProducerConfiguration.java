package br.com.portalcolaborador.colaborador.outbox;

import org.apache.kafka.clients.producer.ProducerRecord;
import org.apache.kafka.clients.producer.RecordMetadata;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.kafka.support.ProducerListener;
import org.slf4j.LoggerFactory;

@Configuration(proxyBeanMethods = false)
public class KafkaProducerConfiguration {
    @Bean
    org.springframework.beans.factory.InitializingBean validarJanelaDePublicacao(
            org.springframework.boot.kafka.autoconfigure.KafkaProperties kafka, OutboxProperties outbox) {
        return () -> {
            long maxBlock = Long.parseLong(kafka.getProducer().getProperties().getOrDefault("max.block.ms", "60000"));
            long delivery = Long.parseLong(kafka.getProducer().getProperties().getOrDefault("delivery.timeout.ms", "120000"));
            long admin = kafka.getAdmin().getOperationTimeout() == null ? 30000 : kafka.getAdmin().getOperationTimeout().toMillis();
            if (maxBlock <= 0 || delivery <= 0 || outbox.getAckTimeout().toMillis() < delivery
                    || outbox.getLease().toMillis() <= maxBlock + outbox.getAckTimeout().toMillis() + admin + 5000) {
                throw new IllegalStateException("Timeouts Kafka incompatíveis com o lease Outbox.");
            }
        };
    }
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
