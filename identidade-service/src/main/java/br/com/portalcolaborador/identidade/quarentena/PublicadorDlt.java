package br.com.portalcolaborador.identidade.quarentena;

import java.util.concurrent.TimeUnit;
import org.apache.kafka.clients.producer.ProducerRecord;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Component;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import tools.jackson.databind.json.JsonMapper;
import br.com.portalcolaborador.identidade.kafka.FalhaConsumo;

@Component
public class PublicadorDlt {
    public static final String TOPIC=QuarentenaStore.TOPIC+".dlt";
    private final br.com.portalcolaborador.identidade.kafka.MetricasResiliencia metrics;
    private final KafkaTemplate<String,String> kafka;private final QuarentenaStore store;
    private final JsonMapper json=JsonMapper.builder().build();
    public PublicadorDlt(KafkaTemplate<String,String> kafka,QuarentenaStore store,br.com.portalcolaborador.identidade.kafka.MetricasResiliencia metrics) { this.kafka=kafka;this.store=store;this.metrics=metrics; }
    public void publicar(Ocorrencia event) {
        if(TransactionSynchronizationManager.isActualTransactionActive()) { throw new IllegalStateException("DLT_FORA_DA_TRANSACAO"); }
        if("CONFIRMADA".equals(event.dlt())) { return; }
        if(event.payload()==null) { throw new FalhaConsumo(FalhaConsumo.Tipo.SUSPENSA,"MATERIAL_INSEGURO"); }
        var metadata=json.createObjectNode();metadata.put("topicoOriginal",event.topico());metadata.put("particaoOriginal",event.particao());
        metadata.put("offsetOriginal",event.offset());metadata.put("ocorrenciaId",event.id().toString());metadata.put("codigo",event.codigo());
        metadata.put("timestamp",event.criadaEm().toString());
        if(event.eventId()!=null) { metadata.put("eventId",event.eventId().toString()); }
        if(event.pessoaId()!=null) { metadata.put("pessoaId",event.pessoaId().toString()); }
        // Novo registro, sem qualquer header/value do original. Observabilidade injeta somente contexto configurado.
        var notification=new ProducerRecord<String,String>(TOPIC,event.particao(),event.pessoaId().toString(),metadata.toString());
        try {
            var ack=kafka.send(notification).get(20,TimeUnit.SECONDS);
            if(ack==null || ack.getRecordMetadata()==null || ack.getRecordMetadata().offset()<0) { throw new IllegalStateException("ACK_INVALIDO"); }
        } catch(InterruptedException ex) {
            Thread.currentThread().interrupt();metrics.dltFalhou();throw new FalhaConsumo(FalhaConsumo.Tipo.TRANSITORIA,"DLT_INDISPONIVEL");
        } catch(Exception ex) { metrics.dltFalhou();throw new FalhaConsumo(FalhaConsumo.Tipo.TRANSITORIA,"DLT_INDISPONIVEL"); }
        try { store.confirmarDlt(event.id());metrics.dltConfirmada(); }
        catch(RuntimeException ex) { metrics.dltFalhou();throw new FalhaConsumo(FalhaConsumo.Tipo.TRANSITORIA,"CONFIRMACAO_DLT_FALHOU"); }
    }
}
