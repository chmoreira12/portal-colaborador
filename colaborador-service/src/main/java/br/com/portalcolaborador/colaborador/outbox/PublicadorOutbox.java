package br.com.portalcolaborador.colaborador.outbox;

import java.util.concurrent.ExecutionException;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;
import org.apache.kafka.clients.producer.ProducerRecord;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

/** Entrega at-least-once; confirmação PostgreSQL só depois do ACK real. */
@Service
public class PublicadorOutbox {
    public static final String TOPICO = "portal.pessoas.cadastro.v1";
    public enum Resultado {
        CONFIRMADO, SEM_LEASE, CONTRATO_INVALIDO, ACK_INCERTO, KAFKA_INDISPONIVEL, CONFIRMACAO_FALHOU, ENVIO_INTERROMPIDO
    }
    private final KafkaTemplate<String, String> kafka;
    private final AquisicoesOutbox aquisicoes;
    private final ContratoCadastro contrato;
    private final OutboxProperties properties;
    public PublicadorOutbox(KafkaTemplate<String, String> kafka, AquisicoesOutbox aquisicoes,
            ContratoCadastro contrato, OutboxProperties properties) {
        this.kafka = kafka; this.aquisicoes = aquisicoes; this.contrato = contrato; this.properties = properties;
    }
    @Transactional(propagation = Propagation.NEVER)
    public Resultado publicar(AquisicaoOutbox claim) {
        if (!aquisicoes.vigente(claim)) { return Resultado.SEM_LEASE; }
        try { contrato.validar(claim.payload()); }
        catch (EventoInvalidoException ex) { return Resultado.CONTRATO_INVALIDO; }
        try {
            // Headers começam vazios: observação nativa injeta W3C do contexto real de envio.
            // Não reutilizar cabeçalhos HTTP, credentials ou payload reconstruído da Pessoa.
            var record = new ProducerRecord<>(TOPICO, claim.pessoaId().toString(), claim.payload());
            var ack = kafka.send(record).get(properties.getAckTimeout().toMillis(), TimeUnit.MILLISECONDS);
            if (ack == null || ack.getRecordMetadata() == null) { return Resultado.ACK_INCERTO; }
        } catch (TimeoutException ex) { return Resultado.ACK_INCERTO; }
        catch (InterruptedException ex) { Thread.currentThread().interrupt(); return Resultado.ENVIO_INTERROMPIDO; }
        catch (ExecutionException | RuntimeException ex) { return Resultado.KAFKA_INDISPONIVEL; }
        try { return aquisicoes.confirmar(claim) ? Resultado.CONFIRMADO : Resultado.SEM_LEASE; }
        catch (RuntimeException ex) {
            // ACK não pode ser desfeito; próxima aquisição poderá republicar mesmo eventId.
            return Resultado.CONFIRMACAO_FALHOU;
        }
    }
}
