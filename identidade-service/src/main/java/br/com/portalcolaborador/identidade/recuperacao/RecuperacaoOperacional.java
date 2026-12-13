package br.com.portalcolaborador.identidade.recuperacao;
import java.time.Duration;
import java.util.*;
import org.apache.kafka.common.TopicPartition;
import org.springframework.kafka.core.ConsumerFactory;
import org.springframework.stereotype.Service;
import br.com.portalcolaborador.identidade.quarentena.*;
import br.com.portalcolaborador.identidade.provisionamento.ContratoCadastro;
@Service
public class RecuperacaoOperacional {
    private final TransacaoRecuperacao transacao;private final AuditoriaRecuperacao auditoria;
    private final ConsumerFactory<String,String> consumers;private final QuarentenaStore store;private final ContratoCadastro contrato;
    public RecuperacaoOperacional(TransacaoRecuperacao transacao,AuditoriaRecuperacao auditoria,ConsumerFactory<String,String> consumers,QuarentenaStore store,ContratoCadastro contrato) {
        this.transacao=transacao;this.auditoria=auditoria;this.consumers=consumers;this.store=store;this.contrato=contrato;
    }
    /** Chamada interna sob autorização operacional externa; responsável não é prova de identidade. */
    public String pessoa(UUID pessoa,PedidoRecuperacao pedido) {
        Objects.requireNonNull(pessoa);Objects.requireNonNull(pedido);
        try { return transacao.pessoa(pessoa,pedido); }
        catch(RuntimeException ex) { return rejeitar(pedido,"pessoas/"+pessoa); }
    }
    public String particao(int partition,PedidoRecuperacao pedido) {
        if(partition<0 || partition>2) { throw new IllegalArgumentException("PARTICAO_INVALIDA"); }
        String recurso="particoes/"+QuarentenaStore.TOPIC+"/"+partition;
        try {
            var previous=auditoria.anterior(pedido,recurso);if(previous!=null) { return previous; }
            var offset=store.suspensao(QuarentenaStore.TOPIC,partition).orElseThrow();
            var consumer=consumers.createConsumer("identidade-recuperacao","recuperacao","",new Properties());
            try {
                var tp=new TopicPartition(QuarentenaStore.TOPIC,partition);consumer.assign(List.of(tp));consumer.seek(tp,offset);
                long deadline=System.nanoTime()+Duration.ofSeconds(15).toNanos();boolean valid=false;
                while(!valid && System.nanoTime()<deadline) {
                    for(var record:consumer.poll(Duration.ofMillis(500))) {
                        if(record.offset()!=offset) { throw new IllegalStateException("REGISTRO_INDISPONIVEL"); }
                        var person=MaterialEvento.pessoa(record.key(),record.value());var event=contrato.validar(record.value());
                        if(!person.equals(event.pessoaId())) { throw new IllegalStateException("IDENTIDADE_AMBIGUA"); }
                        valid=true;break;
                    }
                }
                if(!valid) { throw new IllegalStateException("REGISTRO_INDISPONIVEL"); }
            } finally { consumer.close(Duration.ofSeconds(5)); }
            return transacao.particao(partition,offset,pedido);
        } catch(RuntimeException ex) { return rejeitar(pedido,recurso); }
    }
    private String rejeitar(PedidoRecuperacao pedido,String recurso) {
        try { return auditoria.rejeitar(pedido,recurso); }
        catch(RuntimeException ex) { throw new IllegalStateException("AUDITORIA_RECUPERACAO_INDISPONIVEL"); }
    }
}
