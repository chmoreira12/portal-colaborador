package br.com.portalcolaborador.identidade.conta;
import java.util.UUID;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.*;
@Service
public class ProtecaoPessoa {
    private final br.com.portalcolaborador.identidade.sessao.RevogacaoPersistente revogacao;
    private final JdbcTemplate jdbc;
    public ProtecaoPessoa(JdbcTemplate jdbc,br.com.portalcolaborador.identidade.sessao.RevogacaoPersistente revogacao) { this.jdbc=jdbc;this.revogacao=revogacao; }
    @Transactional(propagation=Propagation.MANDATORY)
    public void bloquear(UUID pessoaId) {
        jdbc.update("INSERT INTO protecoes_pessoa(pessoa_id) VALUES (?) ON CONFLICT DO NOTHING",pessoaId);
        jdbc.queryForObject("SELECT pessoa_id FROM protecoes_pessoa WHERE pessoa_id=? FOR UPDATE",UUID.class,pessoaId);
    }
    /** Contenção técnica fail-closed. Operações administrativas devem usar ContinuidadeAdministrativa. */
    @Transactional(isolation=Isolation.READ_COMMITTED,timeout=10)
    public void restringir(UUID pessoaId,UUID restricaoId,TipoRestricao tipo,long fence) {
        if(pessoaId==null || restricaoId==null || tipo==null || fence<0) { throw new IllegalArgumentException("Restrição inválida."); }
        bloquear(pessoaId);
        jdbc.update("INSERT INTO restricoes_pessoa(id,pessoa_id,tipo,versao_fence) VALUES (?,?,?,?) ON CONFLICT(id) DO NOTHING",restricaoId,pessoaId,tipo.name(),fence);
        boolean same=Boolean.TRUE.equals(jdbc.queryForObject("SELECT pessoa_id=? AND tipo=? AND versao_fence=? FROM restricoes_pessoa WHERE id=?",Boolean.class,pessoaId,tipo.name(),fence,restricaoId));
        if(!same) { throw new IllegalStateException("Identidade de restrição divergente."); }
        revogacao.revogarPessoa(pessoaId,br.com.portalcolaborador.identidade.sessao.MotivoRevogacao.RESTRICAO);
    }
    public boolean quarentenaAberta(UUID pessoaId) {
        return Boolean.TRUE.equals(jdbc.queryForObject("SELECT EXISTS(SELECT 1 FROM quarentenas_pessoa WHERE pessoa_id=? AND estado='ABERTA')",Boolean.class,pessoaId));
    }
    public boolean possuiRestricoes(UUID pessoaId) {
        return Boolean.TRUE.equals(jdbc.queryForObject("SELECT EXISTS(SELECT 1 FROM restricoes_pessoa WHERE pessoa_id=?) OR EXISTS(SELECT 1 FROM quarentenas_pessoa WHERE pessoa_id=? AND estado<>'RESOLVIDA')",Boolean.class,pessoaId,pessoaId));
    }
}
