package br.com.portalcolaborador.identidade.convite;
import java.time.Clock;
import java.util.UUID;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.*;
import br.com.portalcolaborador.identidade.conta.ProtecaoPessoa;
@Service
public class TransacaoAtivacao {
    private final br.com.portalcolaborador.identidade.continuidade.ControleAdministrativo controle;
    private final JdbcTemplate jdbc;private final Clock clock;private final ProtecaoPessoa protecao;private final AuditoriaConvites auditoria;
    public TransacaoAtivacao(JdbcTemplate jdbc,Clock clock,ProtecaoPessoa protecao,AuditoriaConvites auditoria,br.com.portalcolaborador.identidade.continuidade.ControleAdministrativo controle) {
        this.controle=controle;this.jdbc=jdbc;this.clock=clock;this.protecao=protecao;this.auditoria=auditoria;
    }
    @Transactional(isolation=Isolation.READ_COMMITTED,timeout=10)
    public void ativar(String hash,String credencial) {
        var people=jdbc.queryForList("SELECT c.pessoa_id FROM contas c JOIN tokens_ativacao t ON t.conta_id=c.id WHERE t.token_hash=?",UUID.class,hash);
        if(people.isEmpty()) { throw new ConviteInvalidoException(); }
        var pessoa=people.getFirst();controle.bloquear();protecao.bloquear(pessoa);var now=java.sql.Timestamp.from(clock.instant());
        var ids=jdbc.queryForList("SELECT c.id FROM contas c JOIN tokens_ativacao t ON t.conta_id=c.id WHERE t.token_hash=? AND t.finalidade='ATIVACAO' AND t.estado='ATIVO' AND t.expira_em>? AND c.estado_ativacao='PENDENTE_ATIVACAO' AND c.situacao_cadastral='ATIVO'",UUID.class,hash,now);
        if(ids.isEmpty() || protecao.possuiRestricoes(pessoa)) { throw new ConviteInvalidoException(); }
        var conta=ids.getFirst();
        jdbc.update("INSERT INTO credenciais(conta_id,senha_hash,criada_em) VALUES (?,?,?)",conta,credencial,now);
        jdbc.update("UPDATE contas SET estado_ativacao='ATIVA',versao=versao+1,alterado_em=? WHERE id=?",now,conta);
        jdbc.update("UPDATE tokens_ativacao SET estado=CASE WHEN token_hash=? THEN 'CONSUMIDO' ELSE 'REVOGADO' END,encerrado_em=? WHERE conta_id=? AND estado='ATIVO'",hash,now,conta);
        jdbc.update("UPDATE notificacoes_convite SET estado='CANCELADO',cifra=NULL,nonce=NULL,lease_id=NULL,lease_ate=NULL WHERE conta_id=? AND estado IN ('PENDENTE','ENVIANDO')",conta);
        auditoria.registrar(conta,"ATIVACAO");
    }
}
