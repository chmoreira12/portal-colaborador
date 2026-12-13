package br.com.portalcolaborador.identidade.kafka;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import io.micrometer.core.instrument.simple.SimpleMeterRegistry;
import org.junit.jupiter.api.Test;
import br.com.portalcolaborador.identidade.provisionamento.*;
import static org.assertj.core.api.Assertions.*;
import static org.mockito.Mockito.*;
class CadastroListenerTest {
    @Test void shouldCountSuccessOnlyAfterServiceReturnsAndSanitizePersistenceFailure() {
        var service=mock(ProvisionamentoContas.class);
        var metrics=new SimpleMeterRegistry();
        try {
            var listener=new CadastroListener(service,metrics);var record=new ConsumerRecord<>("portal.pessoas.cadastro.v1",0,0L,"key","private payload");
            when(service.processarKafka("key","private payload")).thenReturn(new ResultadoProvisionamento(false,false),new ResultadoProvisionamento(true,false));
            listener.receber(record);listener.receber(record);
            assertThat(metrics.counter("portal.identidade.eventos.processados").count()).isEqualTo(1);
            assertThat(metrics.counter("portal.identidade.eventos.duplicados").count()).isEqualTo(1);
            doThrow(new IllegalStateException("SQL email=private@empresa.example.com")).when(service).processarKafka("key","private payload");
            assertThatThrownBy(()->listener.receber(record)).isInstanceOf(CadastroListener.ConsumoInterrompidoException.class)
                    .hasMessage("KAFKA_CONSUMO_INTERROMPIDO").hasNoCause();
            assertThat(metrics.counter("portal.identidade.eventos.falhas").count()).isEqualTo(1);
            doThrow(new br.com.portalcolaborador.identidade.inbox.IntegridadeEventoException(
                    br.com.portalcolaborador.identidade.inbox.IntegridadeEventoException.Motivo.CHAVE_INVALIDA))
                    .when(service).processarKafka("key","private payload");
            assertThatThrownBy(()->listener.receber(record)).isInstanceOf(CadastroListener.ConsumoInterrompidoException.class).hasNoCause();
            assertThat(metrics.counter("portal.identidade.eventos.falhas").count()).isEqualTo(2);
            metrics.getMeters().forEach(m->assertThat(m.getId().getTags()).isEmpty());
        } finally {
            metrics.close();
        }
    }
}
