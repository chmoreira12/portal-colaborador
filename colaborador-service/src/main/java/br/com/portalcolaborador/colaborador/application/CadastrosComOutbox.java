package br.com.portalcolaborador.colaborador.application;
import java.util.UUID;
import br.com.portalcolaborador.colaborador.outbox.RegistroOutbox;
import br.com.portalcolaborador.colaborador.pessoa.dto.*;
import br.com.portalcolaborador.colaborador.pessoa.repository.PessoaRepository;
import br.com.portalcolaborador.colaborador.pessoa.service.PessoaService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.*;
@Service
public class CadastrosComOutbox {
    private final PessoaService pessoas;private final PessoaRepository repository;private final RegistroOutbox outbox;
    public CadastrosComOutbox(PessoaService pessoas,PessoaRepository repository,RegistroOutbox outbox){this.pessoas=pessoas;this.repository=repository;this.outbox=outbox;}
    @Transactional(propagation=Propagation.MANDATORY)
    public Cadastro cadastrarGerente(GerenteCreateRequest request){return registrar(pessoas.cadastrarGerente(request));}
    @Transactional(propagation=Propagation.MANDATORY)
    public Cadastro cadastrarColaborador(ColaboradorCreateRequest request){return registrar(pessoas.cadastrarColaborador(request));}
    private Cadastro registrar(PessoaResponse resposta){var evento=outbox.registrarCadastro(repository.findById(resposta.id()).orElseThrow());return new Cadastro(resposta,evento.getEventId());}
    public record Cadastro(PessoaResponse resposta,UUID evento){@Override public String toString(){return "CADASTRO_COM_OUTBOX";}}
}
