package br.com.portalcolaborador.colaborador.application;

import java.util.UUID;
import br.com.portalcolaborador.colaborador.idempotencia.*;
import br.com.portalcolaborador.colaborador.pessoa.dto.*;
import br.com.portalcolaborador.colaborador.pessoa.entity.PapelPessoa;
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
    private final IdempotenciaComandos idempotencia;
    private final CadastrosComOutbox cadastros;
    public ComandosCadastrais(SetorService setores, PessoaService pessoas,IdempotenciaComandos idempotencia,CadastrosComOutbox cadastros) {
        this.setores=setores;this.pessoas=pessoas;this.idempotencia=idempotencia;this.cadastros=cadastros;
    }
    @Transactional(isolation = Isolation.READ_COMMITTED)
    public SetorResponse cadastrarSetor(@NotNull @Valid ContextoComando contexto, @NotNull @Valid SetorCreateRequest request) {
        return idempotencia.executar(IdentidadeComando.setor(contexto), request, null, SetorResponse.class,
                () -> setores.cadastrar(request));
    }
    @Transactional(isolation = Isolation.READ_COMMITTED)
    public PessoaResponse cadastrarColaborador(@NotNull @Valid ContextoComando contexto, @NotNull @Valid ColaboradorCreateRequest request) {
        return idempotencia.executar(IdentidadeComando.cadastroPessoa(contexto, PapelPessoa.COLABORADOR), request, null,
                PessoaResponse.class, () -> cadastros.cadastrarColaborador(request).resposta());
    }
    @Transactional(isolation = Isolation.READ_COMMITTED)
    public PessoaResponse cadastrarGerente(@NotNull @Valid ContextoComando contexto, @NotNull @Valid GerenteCreateRequest request) {
        return idempotencia.executar(IdentidadeComando.cadastroPessoa(contexto, PapelPessoa.GERENTE), request, null,
                PessoaResponse.class, () -> cadastros.cadastrarGerente(request).resposta());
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
