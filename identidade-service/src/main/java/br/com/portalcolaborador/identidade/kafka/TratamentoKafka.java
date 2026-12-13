package br.com.portalcolaborador.identidade.kafka;
import java.util.*;
import org.apache.kafka.clients.consumer.*;
import org.apache.kafka.common.TopicPartition;
import org.springframework.kafka.KafkaException;
import org.springframework.kafka.listener.*;
import org.springframework.util.backoff.FixedBackOff;
import br.com.portalcolaborador.identidade.quarentena.*;

/** Seek/pause ficam no CommonErrorHandler, nunca no listener anotado. */
public class TratamentoKafka extends DefaultErrorHandler {
    private final QuarentenaStore store;private final MetricasResiliencia metrics;
    private final ThreadLocal<Boolean> recoveryFailed=new ThreadLocal<>();
    public TratamentoKafka(QuarentenaStore store,PublicadorDlt dlt,MetricasResiliencia metrics) {
        super((record,failure)->{
            var safe=ClassificacaoFalhas.classificar(failure);
            try {
                var original=new ConsumerRecord<String,String>(record.topic(),record.partition(),record.offset(),(String)record.key(),(String)record.value());
                var event=store.registrar(original,safe.codigo());metrics.quarentena();
                if(event.payload()==null) {
                    store.suspender(record.topic(),record.partition(),record.offset(),"MATERIAL_INSEGURO");
                    throw new FalhaConsumo(FalhaConsumo.Tipo.SUSPENSA,"MATERIAL_INSEGURO");
                }
                dlt.publicar(event);
            } catch(FalhaConsumo ex) { throw ex; }
            catch(RuntimeException ex) { throw new FalhaConsumo(FalhaConsumo.Tipo.TRANSITORIA,"RECUPERACAO_INDISPONIVEL"); }
        },new FixedBackOff(5000,FixedBackOff.UNLIMITED_ATTEMPTS));
        this.store=store;this.metrics=metrics;setBackOffFunction((record,failure)->PoliticaRetry.backOff(failure));
        addNotRetryableExceptions(CadastroListener.Permanente.class);setResetStateOnExceptionChange(true);
        setResetStateOnRecoveryFailure(false);setLogLevel(KafkaException.Level.WARN);
        setRetryListeners(new RetryListener() {
            @Override public void failedDelivery(ConsumerRecord<?,?> record,Exception ex,int attempt) {
                if(ClassificacaoFalhas.classificar(ex).tipo()==FalhaConsumo.Tipo.TRANSITORIA && attempt<=3) { metrics.retryAgendado(); }
            }
            @Override public void recoveryFailed(ConsumerRecord<?,?> record,Exception original,Exception failure) { recoveryFailed.set(true); }
        });
    }
    @Override public void handleRemaining(Exception failure,List<ConsumerRecord<?,?>> records,Consumer<?,?> consumer,MessageListenerContainer container) {
        var safe=ClassificacaoFalhas.classificar(failure);metrics.falha(safe.tipo());
        var record=records.getFirst();
        if(safe.tipo()==FalhaConsumo.Tipo.SUSPENSA || safe.tipo()==FalhaConsumo.Tipo.DESCONHECIDA) {
            suspender(safe.codigo(),records,consumer,container);return;
        }
        recoveryFailed.set(false);
        try { super.handleRemaining(failure,records,consumer,container); }
        catch(RuntimeException ex) {
            if(!Boolean.TRUE.equals(recoveryFailed.get())) { throw ex; }
            // Uma falha do recoverer pode ter persistido suspensão, mas nunca confirma o offset.
            try {
                if(store.suspensao(record.topic(),record.partition()).isPresent()) {
                    suspender("PARTICAO_SUSPENSA",records,consumer,container);
                }
            } catch(KafkaException paused) { throw paused; }
            catch(RuntimeException unavailable) { container.pause();metrics.isolamentoIndisponivel(); }
            // Evitar loop agressivo em falha de persistência/ACK. Backoff nativo interrompível.
            new DefaultBackOffHandler().onNextBackOff(container,new FalhaConsumo(FalhaConsumo.Tipo.TRANSITORIA,"RECUPERACAO_INDISPONIVEL"),5000);
            throw new KafkaException("KAFKA_REENTREGA_NECESSARIA");
        } finally { recoveryFailed.remove(); }
    }
    private void suspender(String code,List<ConsumerRecord<?,?>> records,Consumer<?,?> consumer,MessageListenerContainer container) {
        var first=records.getFirst();var tp=new TopicPartition(first.topic(),first.partition());
        try { store.suspender(first.topic(),first.partition(),first.offset(),code);metrics.suspensao(); }
        catch(RuntimeException ex) { container.pause();metrics.isolamentoIndisponivel(); }
        var positions=new LinkedHashMap<TopicPartition,Long>();
        for(var r:records) { positions.merge(new TopicPartition(r.topic(),r.partition()),r.offset(),Math::min); }
        positions.forEach(consumer::seek);container.pausePartition(tp);
        throw new KafkaException("KAFKA_PARTICAO_SUSPENSA");
    }
    @Override public void onPartitionsAssigned(Consumer<?,?> consumer,Collection<TopicPartition> partitions,Runnable publishPause) {
        super.onPartitionsAssigned(consumer,partitions,publishPause);
        try {
            for(var tp:partitions) {
                var offset=store.suspensao(tp.topic(),tp.partition());
                if(offset.isPresent()) { consumer.seek(tp,offset.get());consumer.pause(List.of(tp));publishPause.run(); }
            }
        } catch(RuntimeException ex) { consumer.pause(partitions);metrics.isolamentoIndisponivel();throw new KafkaException("KAFKA_ISOLAMENTO_INDISPONIVEL"); }
    }
    @Override public void handleOtherException(Exception failure,Consumer<?,?> consumer,MessageListenerContainer container,boolean batch) {
        container.pause();metrics.isolamentoIndisponivel();throw new KafkaException("KAFKA_INFRAESTRUTURA_INDISPONIVEL");
    }
}
