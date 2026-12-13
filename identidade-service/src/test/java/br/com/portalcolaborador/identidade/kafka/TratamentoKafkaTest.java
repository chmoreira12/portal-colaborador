package br.com.portalcolaborador.identidade.kafka;
import java.util.*;
import org.apache.kafka.clients.consumer.*;
import org.apache.kafka.common.TopicPartition;
import org.junit.jupiter.api.Test;
import org.springframework.dao.DataAccessResourceFailureException;
import org.springframework.kafka.KafkaException;
import org.springframework.kafka.listener.MessageListenerContainer;
import br.com.portalcolaborador.identidade.quarentena.*;
import static org.assertj.core.api.Assertions.*;
import static org.mockito.Mockito.*;
class TratamentoKafkaTest {
    @Test @SuppressWarnings("unchecked") void shouldFailClosedAndNeverCommitIfDurableIsolationIsUnavailable() {
        var store=mock(QuarentenaStore.class);var dlt=mock(PublicadorDlt.class);var metrics=mock(MetricasResiliencia.class);
        var consumer=(Consumer<Object,Object>)mock(Consumer.class);var container=mock(MessageListenerContainer.class);
        var record=new ConsumerRecord<Object,Object>(QuarentenaStore.TOPIC,1,7,"private key","private body");var tp=new TopicPartition(record.topic(),1);
        doThrow(new DataAccessResourceFailureException("private SQL")).when(store).suspender(anyString(),anyInt(),anyLong(),anyString());
        assertThatThrownBy(()->new TratamentoKafka(store,dlt,metrics).handleRemaining(new IllegalStateException("private"),List.of(record),consumer,container))
            .isInstanceOf(KafkaException.class).hasMessage("KAFKA_PARTICAO_SUSPENSA").hasNoCause();
        verify(container).pause();verify(container).pausePartition(tp);verify(consumer).seek(tp,7L);verifyNoMoreInteractions(consumer);
        verify(metrics).isolamentoIndisponivel();verifyNoInteractions(dlt);
    }
    @Test @SuppressWarnings("unchecked") void shouldPauseAssignmentWithoutLeakingDatabaseFailure() {
        var store=mock(QuarentenaStore.class);var metrics=mock(MetricasResiliencia.class);var consumer=(Consumer<Object,Object>)mock(Consumer.class);
        var partitions=List.of(new TopicPartition(QuarentenaStore.TOPIC,0));
        when(store.suspensao(anyString(),anyInt())).thenThrow(new IllegalStateException("private SQL"));
        assertThatThrownBy(()->new TratamentoKafka(store,mock(PublicadorDlt.class),metrics).onPartitionsAssigned(consumer,partitions,()->{}))
            .hasMessage("KAFKA_ISOLAMENTO_INDISPONIVEL").hasNoCause();
        verify(consumer).pause(partitions);verify(metrics).isolamentoIndisponivel();
    }
}
