package br.com.portalcolaborador.identidade.kafka;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;
import io.micrometer.core.instrument.*;
@Component
public class CadastroListener {
    private static final Logger LOG=LoggerFactory.getLogger(CadastroListener.class);
    private final FluxoCadastroKafka service;
    private final Counter processados,duplicados,falhas,retidos;
    public CadastroListener(FluxoCadastroKafka service,MeterRegistry registry) {
        this.service=service;processados=registry.counter("portal.identidade.eventos.processados");
        duplicados=registry.counter("portal.identidade.eventos.duplicados");falhas=registry.counter("portal.identidade.eventos.falhas");retidos=registry.counter("portal.identidade.eventos.retidos");
    }
    @KafkaListener(id="pessoas-cadastro",topics="portal.pessoas.cadastro.v1",groupId="${spring.kafka.consumer.group-id}")
    public void receber(ConsumerRecord<String,String> record) {
        try {
            // Sem @Transactional no listener: proxy do serviço confirma banco antes de retornar.
            var resultado=service.processar(record);
            switch(resultado) {
                case DUPLICADO -> duplicados.increment();
                case PROCESSADO -> processados.increment();
                case RETIDO -> retidos.increment();
            }
        } catch(RuntimeException ex) {
            falhas.increment();var safe=ClassificacaoFalhas.classificar(ex);var codigo=safe.codigo();
            LOG.warn("KAFKA_CONSUMO_INTERROMPIDO codigo={}",codigo);
            // Não encadear causa SQL/payload em logs do framework.
            throw safe.tipo()==FalhaConsumo.Tipo.TRANSITORIA?new Transitoria(safe):
                safe.tipo()==FalhaConsumo.Tipo.PERMANENTE?new Permanente(safe):new ConsumoInterrompidoException(safe);
        }
    }
    public static class ConsumoInterrompidoException extends FalhaConsumo {
        public ConsumoInterrompidoException(FalhaConsumo safe) { super(safe.tipo(),safe.codigo()); }
    }
    public static class Transitoria extends ConsumoInterrompidoException { public Transitoria(FalhaConsumo safe) { super(safe); } }
    public static class Permanente extends ConsumoInterrompidoException { public Permanente(FalhaConsumo safe) { super(safe); } }
}
