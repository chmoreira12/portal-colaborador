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
    private final br.com.portalcolaborador.identidade.kafka.MetricasResiliencia metrics;
    private final TransacaoRecuperacao transacao;private final AuditoriaRecuperacao auditoria;
    private final ConsumerFactory<String,String> consumers;private final QuarentenaStore store;private final ContratoCadastro contrato;
    public RecuperacaoOperacional(TransacaoRecuperacao transacao,AuditoriaRecuperacao auditoria,ConsumerFactory<String,String> consumers,QuarentenaStore store,ContratoCadastro contrato,br.com.portalcolaborador.identidade.kafka.MetricasResiliencia metrics) {
        this.metrics=metrics;this.transacao=transacao;this.auditoria=auditoria;this.consumers=consumers;this.store=store;this.contrato=contrato;
    }
    /** Chamada interna sob autorização operacional externa; responsável não é prova de identidade. */
    public String pessoa(UUID pessoa,PedidoRecuperacao pedido) {
        Objects.requireNonNull(pessoa);Objects.requireNonNull(pedido);
        try { var result=transacao.pessoa(pessoa,pedido);metrics.recuperacao(result);return normalizar(result); }
        catch(RuntimeException ex) { return rejeitar(pedido,"pessoas/"+pessoa,ex); }
    }
    public String particao(int partition,PedidoRecuperacao pedido) {
        if(partition<0 || partition>2) { throw new IllegalArgumentException("PARTICAO_INVALIDA"); }
        String recurso="particoes/"+QuarentenaStore.TOPIC+"/"+partition;
        try {
            var previous=auditoria.anterior(pedido,recurso);if(previous!=null) { metrics.recuperacao(previous);return normalizar(previous); }
            var offset=store.suspensao(QuarentenaStore.TOPIC,partition).orElseThrow(()->new RecuperacaoRejeitadaException(RecuperacaoRejeitadaException.Codigo.SEM_SUSPENSAO));
            try(var consumer=consumers.createConsumer("identidade-recuperacao","recuperacao","",new Properties())) {
                var tp=new TopicPartition(QuarentenaStore.TOPIC,partition);consumer.assign(List.of(tp));consumer.seek(tp,offset);
                long deadline=System.nanoTime()+Duration.ofSeconds(15).toNanos();boolean valid=false;
                while(!valid && System.nanoTime()<deadline) {
                    var records=consumer.poll(Duration.ofMillis(500)).iterator();
                    if(records.hasNext()) {
                        var record=records.next();
                        if(record.offset()!=offset) { throw new RecuperacaoRejeitadaException(RecuperacaoRejeitadaException.Codigo.REGISTRO_INDISPONIVEL); }
                        var person=MaterialEvento.pessoa(record.key(),record.value());var event=contrato.validar(record.value());
                        if(!person.equals(event.pessoaId())) { throw new RecuperacaoRejeitadaException(RecuperacaoRejeitadaException.Codigo.IDENTIDADE_AMBIGUA); }
                        store.conferirRetomada(record);valid=true;
                    }
                }
                if(!valid) { throw new RecuperacaoRejeitadaException(RecuperacaoRejeitadaException.Codigo.REGISTRO_INDISPONIVEL); }
            }
            var result=transacao.particao(partition,offset,pedido);metrics.recuperacao(result);return normalizar(result);
        } catch(RuntimeException ex) { return rejeitar(pedido,recurso,ex); }
    }
    private String normalizar(String resultado) { return resultado.startsWith("REJEITADA")?"REJEITADA":resultado; }
    private String rejeitar(PedidoRecuperacao pedido,String recurso,RuntimeException failure) {
        var safe=br.com.portalcolaborador.identidade.kafka.ClassificacaoFalhas.classificar(failure);
        String codigo=failure instanceof RecuperacaoRejeitadaException rejected?rejected.codigo().name():
            safe.tipo()==br.com.portalcolaborador.identidade.kafka.FalhaConsumo.Tipo.DESCONHECIDA?"FALHA_INTERNA":safe.codigo();
        org.slf4j.LoggerFactory.getLogger(RecuperacaoOperacional.class).warn("RECUPERACAO_REJEITADA codigo={}",codigo);
        try { var result=auditoria.rejeitar(pedido,recurso,codigo);metrics.recuperacao(result);return normalizar(result); }
        catch(RuntimeException ex) { throw new IllegalStateException("AUDITORIA_RECUPERACAO_INDISPONIVEL"); }
    }
}
