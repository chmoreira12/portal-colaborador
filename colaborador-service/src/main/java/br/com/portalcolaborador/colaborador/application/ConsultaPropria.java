package br.com.portalcolaborador.colaborador.application;

import java.util.UUID;
import br.com.portalcolaborador.colaborador.pessoa.dto.MeusDadosResponse;
import br.com.portalcolaborador.colaborador.pessoa.entity.SituacaoPessoa;
import br.com.portalcolaborador.colaborador.pessoa.service.PessoaService;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.stereotype.Service;

/** Fronteira de consulta própria: nenhum argumento pode selecionar outro titular. */
@Service
public class ConsultaPropria {
    private final PessoaService pessoas;

    public ConsultaPropria(PessoaService pessoas) {
        this.pessoas = pessoas;
    }

    @PreAuthorize("isAuthenticated() and hasAnyRole('GERENTE','COLABORADOR')")
    public MeusDadosResponse consultar() {
        var autenticacao = SecurityContextHolder.getContext().getAuthentication();
        if (!(autenticacao instanceof JwtAuthenticationToken jwt)) {
            throw new AccessDeniedException("ACESSO_NEGADO");
        }
        // O provider já verificou o UUID canônico, o papel exclusivo e a sessão autoritativa.
        UUID titular = UUID.fromString(jwt.getToken().getSubject());
        boolean gerente = jwt.getAuthorities().stream().anyMatch(a -> "ROLE_GERENTE".equals(a.getAuthority()));
        var pessoa = gerente ? pessoas.buscarGerentePorId(titular) : pessoas.buscarColaboradorPorId(titular);
        // Não entregar dados se o cadastro local indicar inelegibilidade, mesmo diante de divergência remota.
        if (pessoa.situacao() != SituacaoPessoa.ATIVO) {
            throw new AccessDeniedException("ACESSO_NEGADO");
        }
        return MeusDadosResponse.de(pessoa);
    }
}
