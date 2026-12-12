package br.com.portalcolaborador.colaborador.application;

import java.util.UUID;
import br.com.portalcolaborador.colaborador.idempotencia.*;
import br.com.portalcolaborador.colaborador.outbox.RegistroOutbox;
import br.com.portalcolaborador.colaborador.pessoa.dto.*;
import br.com.portalcolaborador.colaborador.pessoa.entity.PapelPessoa;
import br.com.portalcolaborador.colaborador.pessoa.repository.PessoaRepository;
import br.com.portalcolaborador.colaborador.pessoa.service.PessoaService;
import br.com.portalcolaborador.colaborador.setor.dto.*;
import br.com.portalcolaborador.colaborador.setor.service.SetorService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.validation.annotation.Validated;

/** Entrada interna de comandos. A API futura deve autorizar e usar exclusivamente esta composição. */
@Service
@Validated
public class ComandosCadastrais {
    private final SetorService setores;
    private final PessoaService pessoas;
    private final PessoaRepository repository;
    private final IdempotenciaComandos idempotencia;
    private final RegistroOutbox outbox;
    public ComandosCadastrais(SetorService setores, PessoaService pessoas, PessoaRepository repository,
            IdempotenciaComandos idempotencia, RegistroOutbox outbox) {
        this.setores = setores; this.pessoas = pessoas; this.repository = repository;
        this.idempotencia = idempotencia; this.outbox = outbox;
    }
    @Transactional(isolation = Isolation.READ_COMMITTED)
    public SetorResponse cadastrarSetor(@NotNull @Valid ContextoComando contexto, @NotNull @Valid SetorCreateRequest request) {
        return idempotencia.executar(IdentidadeComando.setor(contexto), request, null, SetorResponse.class,
                () -> setores.cadastrar(request));
    }
    @Transactional(isolation = Isolation.READ_COMMITTED)
    public PessoaResponse cadastrarColaborador(@NotNull @Valid ContextoComando contexto, @NotNull @Valid ColaboradorCreateRequest request) {
        return idempotencia.executar(IdentidadeComando.cadastroPessoa(contexto, PapelPessoa.COLABORADOR), request, null,
                PessoaResponse.class, () -> registrarEvento(pessoas.cadastrarColaborador(request)));
    }
    @Transactional(isolation = Isolation.READ_COMMITTED)
    public PessoaResponse cadastrarGerente(@NotNull @Valid ContextoComando contexto, @NotNull @Valid GerenteCreateRequest request) {
        return idempotencia.executar(IdentidadeComando.cadastroPessoa(contexto, PapelPessoa.GERENTE), request, null,
                PessoaResponse.class, () -> registrarEvento(pessoas.cadastrarGerente(request)));
    }
    private PessoaResponse registrarEvento(PessoaResponse response) {
        outbox.registrarCadastro(repository.findById(response.id()).orElseThrow());
        return response;
    }
    @Transactional(isolation = Isolation.READ_COMMITTED)
    public PessoaResponse atualizarColaborador(@NotNull @Valid ContextoComando contexto, @NotNull UUID id,
            @NotNull @PositiveOrZero Long versao, @NotNull @Valid ColaboradorDadosNaoSensiveisRequest request) {
        return idempotencia.executar(IdentidadeComando.atualizarPessoa(contexto, id), request, versao, PessoaResponse.class,
                () -> pessoas.atualizarColaborador(id, versao, request));
    }
    @Transactional(isolation = Isolation.READ_COMMITTED)
    public PessoaResponse atualizarGerente(@NotNull @Valid ContextoComando contexto, @NotNull UUID id,
            @NotNull @PositiveOrZero Long versao, @NotNull @Valid GerenteDadosNaoSensiveisRequest request) {
        return idempotencia.executar(IdentidadeComando.atualizarPessoa(contexto, id), request, versao, PessoaResponse.class,
                () -> pessoas.atualizarGerente(id, versao, request));
    }
}
