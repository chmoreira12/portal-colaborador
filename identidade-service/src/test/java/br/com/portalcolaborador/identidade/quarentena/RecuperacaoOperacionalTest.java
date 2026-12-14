package br.com.portalcolaborador.identidade.quarentena;

import java.time.Duration;
import java.util.*;
import org.apache.kafka.clients.consumer.*;
import org.apache.kafka.common.TopicPartition;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.kafka.core.ConsumerFactory;
import br.com.portalcolaborador.identidade.inbox.EventoCadastro;
import br.com.portalcolaborador.identidade.kafka.MetricasResiliencia;
import br.com.portalcolaborador.identidade.provisionamento.ContratoCadastro;
import br.com.portalcolaborador.identidade.recuperacao.*;
import static org.assertj.core.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class RecuperacaoOperacionalTest {
    @Mock ConsumerFactory<String,String> factory;
    @Mock Consumer<String,String> consumer;
    @Mock TransacaoRecuperacao transaction;
    @Mock AuditoriaRecuperacao audit;
    @Mock QuarentenaStore store;
    @Mock ContratoCadastro contract;
    @Mock MetricasResiliencia metrics;
    private RecuperacaoOperacional service;
    private final TopicPartition partition=new TopicPartition(QuarentenaStore.TOPIC,0);
    private final UUID person=UUID.randomUUID();
    private final PedidoRecuperacao request=new PedidoRecuperacao(UUID.randomUUID(),"iam:operador",PedidoRecuperacao.Motivo.ANALISE_CONCLUIDA);

    @BeforeEach void prepare() {
        service=new RecuperacaoOperacional(transaction,audit,factory,store,contract,metrics);
        when(store.suspensao(QuarentenaStore.TOPIC,0)).thenReturn(Optional.of(7L));
        when(factory.createConsumer(eq("identidade-recuperacao"),eq("recuperacao"),eq(""),any(Properties.class))).thenReturn(consumer);
    }
    private ConsumerRecord<String,String> record(long offset) {
        return new ConsumerRecord<>(QuarentenaStore.TOPIC,0,offset,person.toString(),"{\"pessoaId\":\""+person+"\"}");
    }
    private ConsumerRecords<String,String> records(ConsumerRecord<String,String> record) {
        return new ConsumerRecords<>(Map.of(partition,List.of(record)),Map.of());
    }
    @Test void shouldCloseExactlyOnceBeforeReleasingPartitionAfterEmptyPoll() {
        var record=record(7);
        when(consumer.poll(Duration.ofMillis(500))).thenReturn(ConsumerRecords.empty(),records(record));
        when(contract.validar(record.value())).thenReturn(new EventoCadastro(UUID.randomUUID(),"PESSOA_CADASTRADA",1,java.time.Instant.now(),"colaborador-service",person,1,null,null));
        when(transaction.particao(0,7,request)).thenReturn("CONCLUIDA");
        assertThat(service.particao(0,request)).isEqualTo("CONCLUIDA");
        var order=inOrder(consumer,store,transaction);
        order.verify(consumer).assign(List.of(partition));order.verify(consumer).seek(partition,7);
        order.verify(consumer,times(2)).poll(Duration.ofMillis(500));
        order.verify(store).conferirRetomada(record);order.verify(consumer).close();
        order.verify(transaction).particao(0,7,request);
        verify(consumer,times(1)).close();verifyNoMoreInteractions(consumer);
    }
    @Test void shouldRejectFirstRecordWithWrongOffsetWithoutSkippingToLaterRecord() {
        when(consumer.poll(Duration.ofMillis(500))).thenReturn(new ConsumerRecords<>(Map.of(partition,List.of(record(8),record(7))),Map.of()));
        when(audit.rejeitar(eq(request),anyString(),eq("REGISTRO_INDISPONIVEL"))).thenReturn("REJEITADA_REGISTRO_INDISPONIVEL");
        assertThat(service.particao(0,request)).isEqualTo("REJEITADA");
        verify(consumer).close();verifyNoInteractions(transaction,contract);
        verify(store,never()).conferirRetomada(any());
    }
    @Test void shouldCloseAndAuditPollFailureWithoutReleasingPartition() {
        when(consumer.poll(Duration.ofMillis(500))).thenThrow(new IllegalStateException("private-data"));
        when(audit.rejeitar(eq(request),anyString(),eq("FALHA_INTERNA"))).thenReturn("REJEITADA_FALHA_INTERNA");
        assertThat(service.particao(0,request)).isEqualTo("REJEITADA");
        verify(consumer).close();verifyNoInteractions(transaction,contract);
    }
}
