package br.com.portalcolaborador.colaborador.bootstrap;
import java.time.Instant;
import java.util.UUID;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.*;
@Component
public class ControleBootstrap {
    private final JdbcTemplate jdbc;
    public ControleBootstrap(JdbcTemplate jdbc) { this.jdbc=jdbc; }
    @Transactional(propagation=Propagation.MANDATORY)
    public Estado bloquear() {
        return jdbc.queryForObject("SELECT *,encode(impressao,'hex') AS assinatura FROM controle_bootstrap WHERE id=1 FOR UPDATE",(rs,row)->new Estado(rs.getString("estado"),rs.getObject("operacao_id",UUID.class),rs.getObject("pessoa_id",UUID.class),rs.getObject("evento_id",UUID.class),rs.getString("responsavel"),rs.getString("chave_versao"),rs.getString("assinatura")));
    }
    @Transactional(propagation=Propagation.MANDATORY)
    public void concluir(UUID operacao,UUID pessoa,UUID evento,String responsavel,String versao,byte[] impressao) {
        if(jdbc.update("UPDATE controle_bootstrap SET estado='INICIALIZADO',operacao_id=?,pessoa_id=?,evento_id=?,responsavel=?,chave_versao=?,impressao=?,canonicalizacao=1,concluido_em=? WHERE id=1 AND estado='NAO_INICIALIZADO'",operacao,pessoa,evento,responsavel,versao,impressao,java.sql.Timestamp.from(Instant.now()))!=1) {
            throw new IllegalStateException("CONTROLE_BOOTSTRAP_DIVERGENTE");
        }
    }
    public record Estado(String estado,UUID operacao,UUID pessoa,UUID evento,String responsavel,String versao,String impressao) {
        @Override public String toString() {return "CONTROLE_BOOTSTRAP";}
    }
}
