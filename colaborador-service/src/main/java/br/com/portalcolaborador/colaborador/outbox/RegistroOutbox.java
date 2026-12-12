package br.com.portalcolaborador.colaborador.outbox;
import br.com.portalcolaborador.colaborador.pessoa.entity.Pessoa;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import tools.jackson.databind.ObjectMapper;

@Service
public class RegistroOutbox {
    private final OutboxRepository repository;
    private final ObjectMapper json;
    private final ContratoCadastro contrato;
    public RegistroOutbox(OutboxRepository repository, ObjectMapper json, ContratoCadastro contrato) { this.repository = repository; this.json = json; this.contrato = contrato; }
    @Transactional(propagation = Propagation.MANDATORY)
    public EventoOutbox registrarCadastro(Pessoa pessoa) {
        var evento = PessoaCadastrada.de(pessoa);
        contrato.validarEmail(pessoa.getEmailCorporativo());
        var payload = json.writeValueAsString(evento);
        contrato.validar(payload);
        return repository.saveAndFlush(new EventoOutbox(evento, payload));
    }
}
