package br.com.portalcolaborador.identidade.kafka;
import java.sql.SQLException;
import java.util.UUID;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.junit.jupiter.api.Test;
import org.springframework.dao.DataAccessResourceFailureException;
import org.springframework.transaction.*;
import org.springframework.transaction.support.SimpleTransactionStatus;
import br.com.portalcolaborador.identidade.quarentena.QuarentenaStore;
import br.com.portalcolaborador.identidade.provisionamento.*;
import static org.assertj.core.api.Assertions.*;
import static org.mockito.Mockito.*;
class FluxoCadastroKafkaTest {
    @Test void shouldPreserveSafeOriginalClassificationIfRollbackAlsoFails() {
        var store=mock(QuarentenaStore.class);var service=mock(ProvisionamentoContas.class);var manager=mock(PlatformTransactionManager.class);
        when(manager.getTransaction(any())).thenReturn(new SimpleTransactionStatus());
        when(store.suspensao(anyString(),anyInt())).thenThrow(new DataAccessResourceFailureException("private SQL",new SQLException("private","08006")));
        doThrow(new IllegalStateException("private rollback")).when(manager).rollback(any());
        var flow=new FluxoCadastroKafka(store,service,manager);
        assertThatThrownBy(()->flow.processar(new ConsumerRecord<>(QuarentenaStore.TOPIC,0,0,UUID.randomUUID().toString(),"{}")))
            .isInstanceOfSatisfying(FalhaConsumo.class,error->{assertThat(error.tipo()).isEqualTo(FalhaConsumo.Tipo.TRANSITORIA);assertThat(error).hasNoCause();});
        verify(manager).rollback(any());verifyNoInteractions(service);
    }
    @Test void shouldKeepUnknownCommitFailureConservative() {
        var store=mock(QuarentenaStore.class);var service=mock(ProvisionamentoContas.class);var manager=mock(PlatformTransactionManager.class);
        var person=UUID.randomUUID();when(manager.getTransaction(any())).thenReturn(new SimpleTransactionStatus());
        when(service.processarKafka(anyString(),anyString())).thenReturn(new ResultadoProvisionamento(false,false));
        doThrow(new IllegalStateException("private commit")).when(manager).commit(any());
        assertThatThrownBy(()->new FluxoCadastroKafka(store,service,manager).processar(new ConsumerRecord<>(QuarentenaStore.TOPIC,0,0,person.toString(),"{}")))
            .isInstanceOfSatisfying(FalhaConsumo.class,error->{assertThat(error.tipo()).isEqualTo(FalhaConsumo.Tipo.DESCONHECIDA);assertThat(error).hasNoCause();});
    }
}
