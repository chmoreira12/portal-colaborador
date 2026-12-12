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
    public RegistroOutbox(OutboxRepository repository, ObjectMapper json) { this.repository = repository; this.json = json; }
    @Transactional(propagation = Propagation.MANDATORY)
    public EventoOutbox registrarCadastro(Pessoa pessoa) {
        var evento = PessoaCadastrada.de(pessoa);
        return repository.saveAndFlush(new EventoOutbox(evento, json.writeValueAsString(evento)));
    }
}
