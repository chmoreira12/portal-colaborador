package br.com.portalcolaborador.colaborador.application;

import java.util.UUID;
import br.com.portalcolaborador.colaborador.common.dto.PageResponse;
import br.com.portalcolaborador.colaborador.idempotencia.ContextoComando;
import br.com.portalcolaborador.colaborador.pessoa.dto.*;
import br.com.portalcolaborador.colaborador.pessoa.service.PessoaService;
import br.com.portalcolaborador.colaborador.setor.dto.*;
import br.com.portalcolaborador.colaborador.setor.service.SetorService;
import org.springframework.data.domain.Pageable;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;

/** Fronteira de aplicação administrativa; os serviços de domínio continuam disponíveis aos fluxos internos. */
@Service
@PreAuthorize("isAuthenticated() and hasRole('GERENTE')")
public class AdministracaoCadastral {
    private final ComandosCadastrais comandos;
    private final SetorService setores;
    private final PessoaService pessoas;

    public AdministracaoCadastral(ComandosCadastrais comandos, SetorService setores, PessoaService pessoas) {
        this.comandos = comandos;
        this.setores = setores;
        this.pessoas = pessoas;
    }

    public SetorResponse cadastrarSetor(ContextoComando contexto, SetorCreateRequest entrada) {
        conferirAtor(contexto);
        return comandos.cadastrarSetor(contexto, entrada);
    }

    public PessoaResponse cadastrarColaborador(ContextoComando contexto, ColaboradorCreateRequest entrada) {
        conferirAtor(contexto);
        return comandos.cadastrarColaborador(contexto, entrada);
    }

    public PessoaResponse cadastrarGerente(ContextoComando contexto, GerenteCreateRequest entrada) {
        conferirAtor(contexto);
        return comandos.cadastrarGerente(contexto, entrada);
    }

    public SetorResponse buscarSetor(UUID id) {
        return setores.buscarPorId(id);
    }

    public PageResponse<SetorResumoResponse> listarSetores(SetorFiltro filtro, Pageable pagina) {
        return setores.listar(filtro, pagina);
    }

    public SetorResponse atualizarSetor(UUID id, long versao, SetorUpdateRequest entrada) {
        return setores.atualizar(id, versao, entrada);
    }

    public SetorResponse alterarSituacaoSetor(UUID id, long versao, SituacaoRequest entrada) {
        return setores.alterarSituacao(id, versao, entrada);
    }

    public PessoaResponse buscarColaborador(UUID id) {
        return pessoas.buscarColaboradorPorId(id);
    }

    public PageResponse<PessoaResumoResponse> listarColaboradores(PessoaFiltro filtro, Pageable pagina) {
        return pessoas.listarColaboradores(filtro, pagina);
    }

    public PessoaResponse buscarGerente(UUID id) {
        return pessoas.buscarGerentePorId(id);
    }

    public PageResponse<PessoaResumoResponse> listarGerentes(PessoaFiltro filtro, Pageable pagina) {
        return pessoas.listarGerentes(filtro, pagina);
    }

    private static void conferirAtor(ContextoComando contexto) {
        var autenticacao = SecurityContextHolder.getContext().getAuthentication();
        if (autenticacao == null || contexto == null || !contexto.ator().toString().equals(autenticacao.getName())) {
            throw new AccessDeniedException("ACESSO_NEGADO");
        }
    }
}
