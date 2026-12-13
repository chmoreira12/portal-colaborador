package br.com.portalcolaborador.identidade.kafka;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.springframework.stereotype.Service;
import org.springframework.transaction.*;
import org.springframework.transaction.support.TransactionTemplate;
import br.com.portalcolaborador.identidade.quarentena.*;
import br.com.portalcolaborador.identidade.provisionamento.ProvisionamentoContas;
@Service
public class FluxoCadastroKafka {
    public enum Resultado { PROCESSADO, DUPLICADO, RETIDO }
    private final QuarentenaStore store;private final ProvisionamentoContas service;private final TransactionTemplate transaction;
    public FluxoCadastroKafka(QuarentenaStore store,ProvisionamentoContas service,PlatformTransactionManager manager) {
        this.store=store;this.service=service;transaction=new TransactionTemplate(manager);
        transaction.setIsolationLevel(TransactionDefinition.ISOLATION_READ_COMMITTED);transaction.setTimeout(10);
    }
    public Resultado processar(ConsumerRecord<String,String> record) {
        var original=new java.util.concurrent.atomic.AtomicReference<FalhaConsumo>();
        try {
            return transaction.execute(status->{
                try { return aplicar(record); }
                catch(RuntimeException ex) { var safe=ClassificacaoFalhas.classificar(ex);original.set(safe);throw safe; }
            });
        } catch(RuntimeException ex) {
            // Rollback pode sobrescrever a falha original com SQLException sem SQLSTATE.
            // Preservar somente a classificação segura capturada antes de sair da transação.
            throw original.get()!=null?original.get():ClassificacaoFalhas.classificar(ex);
        }
    }
    private Resultado aplicar(ConsumerRecord<String,String> record) {
        var blocked=store.suspensao(record.topic(),record.partition());
        if(blocked.isPresent() && record.offset()>=blocked.get()) { throw new FalhaConsumo(FalhaConsumo.Tipo.SUSPENSA,"PARTICAO_SUSPENSA"); }
        // Identidade da chave é verificada mesmo se o schema for inválido.
        MaterialEvento.pessoa(record.key(),record.value());
        if(store.reterSeAberta(record)) { return Resultado.RETIDO; }
        return service.processarKafka(record.key(),record.value()).duplicado()?Resultado.DUPLICADO:Resultado.PROCESSADO;
    }
}
