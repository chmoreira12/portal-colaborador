package br.com.portalcolaborador.identidade.kafka;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;
import io.micrometer.core.instrument.*;
import br.com.portalcolaborador.identidade.provisionamento.ProvisionamentoContas;
import br.com.portalcolaborador.identidade.inbox.IntegridadeEventoException;
@Component
public class CadastroListener {
    private static final Logger LOG=LoggerFactory.getLogger(CadastroListener.class);
    private final ProvisionamentoContas service;
    private final Counter processados,duplicados,falhas;
    public CadastroListener(ProvisionamentoContas service,MeterRegistry registry) {
        this.service=service;processados=registry.counter("portal.identidade.eventos.processados");
        duplicados=registry.counter("portal.identidade.eventos.duplicados");falhas=registry.counter("portal.identidade.eventos.falhas");
    }
    @KafkaListener(id="pessoas-cadastro",topics="portal.pessoas.cadastro.v1",groupId="${spring.kafka.consumer.group-id}")
    public void receber(ConsumerRecord<String,String> record) {
        try {
            // Sem @Transactional no listener: proxy do serviço confirma banco antes de retornar.
            var resultado=service.processarKafka(record.key(),record.value());
            if(resultado.duplicado()) { duplicados.increment(); } else { processados.increment(); }
        } catch(RuntimeException ex) {
            falhas.increment();var codigo=ex instanceof IntegridadeEventoException integrity ? integrity.getMotivo().name() : "PERSISTENCIA_FALHOU";
            LOG.warn("KAFKA_CONSUMO_INTERROMPIDO codigo={}",codigo);
            // Não encadear causa SQL/payload em logs do framework.
            throw new ConsumoInterrompidoException();
        }
    }
    public static class ConsumoInterrompidoException extends RuntimeException {
        public ConsumoInterrompidoException() { super("KAFKA_CONSUMO_INTERROMPIDO"); }
    }
}
