package br.com.portalcolaborador.colaborador.outbox;

import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import org.apache.kafka.clients.producer.ProducerRecord;
import org.apache.kafka.clients.producer.RecordMetadata;
import org.junit.jupiter.api.Test;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.support.SendResult;
import static org.assertj.core.api.Assertions.*;
import static org.mockito.Mockito.*;
import static org.mockito.ArgumentMatchers.*;

class PublicadorOutboxTest {
    @SuppressWarnings("unchecked") private final KafkaTemplate<String,String> kafka = mock(KafkaTemplate.class);
    private final AquisicoesOutbox claims = mock(AquisicoesOutbox.class);
    private final ContratoCadastro contrato = mock(ContratoCadastro.class);
    private final OutboxProperties properties = new OutboxProperties();
    private final PublicadorOutbox publisher = new PublicadorOutbox(kafka,claims,contrato,properties);
    private final AquisicaoOutbox claim = new AquisicaoOutbox(UUID.randomUUID(),UUID.randomUUID(),1,"payload original",UUID.randomUUID(),1,false);
    private void ack() {
        var record = new ProducerRecord<>(PublicadorOutbox.TOPICO,claim.pessoaId().toString(),claim.payload());
        when(kafka.send(any(ProducerRecord.class))).thenReturn(CompletableFuture.completedFuture(new SendResult<>(record,mock(RecordMetadata.class))));
    }
    @Test void shouldPublishOriginalKeyAndPayloadThenConfirmOnlyAfterAcknowledgment() {
        when(claims.vigente(claim)).thenReturn(true);when(claims.confirmar(claim)).thenReturn(true);ack();
        assertThat(publisher.publicar(claim)).isEqualTo(PublicadorOutbox.Resultado.CONFIRMADO);
        var order = inOrder(contrato,kafka,claims);order.verify(claims).vigente(claim);order.verify(contrato).validar(claim.payload());
        order.verify(kafka).send(argThat((ProducerRecord<String,String> record) -> record.key().equals(claim.pessoaId().toString())
                && record.value().equals(claim.payload()) && record.topic().equals(PublicadorOutbox.TOPICO)));
        order.verify(claims).confirmar(claim);
    }
    @Test void shouldFenceOldWorkerAndRefuseInvalidHistoricalPayload() {
        assertThat(publisher.publicar(claim)).isEqualTo(PublicadorOutbox.Resultado.SEM_LEASE);verifyNoInteractions(kafka);
        when(claims.vigente(claim)).thenReturn(true);doThrow(new EventoInvalidoException()).when(contrato).validar(claim.payload());
        assertThat(publisher.publicar(claim)).isEqualTo(PublicadorOutbox.Resultado.CONTRATO_INVALIDO);
        verifyNoInteractions(kafka);verify(claims,never()).confirmar(any());
    }
    @Test void shouldNotConfirmFailedOrUncertainSend() {
        when(claims.vigente(claim)).thenReturn(true);
        when(kafka.send(any(ProducerRecord.class))).thenReturn(CompletableFuture.failedFuture(new IllegalStateException("email=ficticio@empresa.example.com")));
        assertThat(publisher.publicar(claim)).isEqualTo(PublicadorOutbox.Resultado.KAFKA_INDISPONIVEL);
        verify(claims,never()).confirmar(any());
        var future = mock(CompletableFuture.class);
        try { when(future.get(anyLong(),eq(java.util.concurrent.TimeUnit.MILLISECONDS))).thenThrow(new java.util.concurrent.TimeoutException()); }
        catch (Exception ex) { throw new AssertionError(ex); }
        when(kafka.send(any(ProducerRecord.class))).thenReturn(future);
        assertThat(publisher.publicar(claim)).isEqualTo(PublicadorOutbox.Resultado.ACK_INCERTO);
        verify(claims,never()).confirmar(any());
    }
    @Test void shouldPreserveUncertaintyAfterAckAndDatabaseFailureOrExpiredFencing() {
        when(claims.vigente(claim)).thenReturn(true);ack();
        when(claims.confirmar(claim)).thenThrow(new IllegalStateException("internal"));
        assertThat(publisher.publicar(claim)).isEqualTo(PublicadorOutbox.Resultado.CONFIRMACAO_FALHOU);
        reset(claims);when(claims.vigente(claim)).thenReturn(true);when(claims.confirmar(claim)).thenReturn(false);
        assertThat(publisher.publicar(claim)).isEqualTo(PublicadorOutbox.Resultado.SEM_LEASE);
    }
}
