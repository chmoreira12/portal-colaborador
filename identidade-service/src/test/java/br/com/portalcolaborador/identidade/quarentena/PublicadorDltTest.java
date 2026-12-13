package br.com.portalcolaborador.identidade.quarentena;
import java.time.Instant;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import org.apache.kafka.clients.producer.*;
import org.apache.kafka.common.TopicPartition;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.support.SendResult;
import static org.assertj.core.api.Assertions.*;
import static org.mockito.Mockito.*;
class PublicadorDltTest {
    private Ocorrencia event() { return new Ocorrencia(UUID.randomUUID(),QuarentenaStore.TOPIC,0,3,UUID.randomUUID(),UUID.randomUUID(),1L,
        "private@empresa.example.com","CONTRATO_INVALIDO","ORIGEM","PENDENTE","PENDENTE",Instant.parse("2026-01-01T00:00:00Z")); }
    @Test @SuppressWarnings("unchecked") void shouldOnlyConfirmAfterAckAndNeverCopyPayloadOrHeaders() {
        var kafka=(KafkaTemplate<String,String>)mock(KafkaTemplate.class);var store=mock(QuarentenaStore.class);var event=event();
        var future=new CompletableFuture<SendResult<String,String>>();
        when(kafka.send(any(ProducerRecord.class))).thenAnswer(invocation->{
            verifyNoInteractions(store);var r=(ProducerRecord<String,String>)invocation.getArgument(0);
            future.complete(new SendResult<>(r,new RecordMetadata(new TopicPartition(r.topic(),0),0,0,0,0,0)));return future;
        });
        new PublicadorDlt(kafka,store,mock(br.com.portalcolaborador.identidade.kafka.MetricasResiliencia.class)).publicar(event);
        var captor=ArgumentCaptor.forClass(ProducerRecord.class);verify(kafka).send(captor.capture());
        assertThat(captor.getValue().value().toString()).contains(event.id().toString()).doesNotContain("private@","payload","exception","stack");
        assertThat(captor.getValue().headers()).isEmpty();verify(store).confirmarDlt(event.id());
    }
    @Test @SuppressWarnings("unchecked") void shouldNotConfirmFailedSendAndSanitizeFailureAfterAck() {
        var kafka=(KafkaTemplate<String,String>)mock(KafkaTemplate.class);var store=mock(QuarentenaStore.class);var publisher=new PublicadorDlt(kafka,store,mock(br.com.portalcolaborador.identidade.kafka.MetricasResiliencia.class));var event=event();
        when(kafka.send(any(ProducerRecord.class))).thenReturn(CompletableFuture.failedFuture(new IllegalStateException("private SQL")));
        assertThatThrownBy(()->publisher.publicar(event)).hasNoCause().hasMessage("KAFKA_CONSUMO_INTERROMPIDO");verifyNoInteractions(store);
        doAnswer(invocation->{var r=(ProducerRecord<String,String>)invocation.getArgument(0);return CompletableFuture.completedFuture(new SendResult<>(r,new RecordMetadata(new TopicPartition(r.topic(),0),0,0,0,0,0)));}).when(kafka).send(any(ProducerRecord.class));
        doThrow(new IllegalStateException("private SQL")).when(store).confirmarDlt(event.id());
        assertThatThrownBy(()->publisher.publicar(event)).hasNoCause().hasMessage("KAFKA_CONSUMO_INTERROMPIDO");
    }
}
