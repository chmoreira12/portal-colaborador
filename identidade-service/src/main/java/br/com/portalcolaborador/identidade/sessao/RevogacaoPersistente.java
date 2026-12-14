package br.com.portalcolaborador.identidade.sessao;

import java.sql.Timestamp;
import java.time.Clock;
import java.util.UUID;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.*;

/** Chamador deve possuir a âncora da pessoa; nunca adquire organização depois dela. */
@Component
public class RevogacaoPersistente {
    private final JdbcTemplate jdbc;private final Clock clock;private final AuditoriaSessoes auditoria;
    public RevogacaoPersistente(JdbcTemplate jdbc,Clock clock,AuditoriaSessoes auditoria) {this.jdbc=jdbc;this.clock=clock;this.auditoria=auditoria;}
    @Transactional(propagation=Propagation.MANDATORY)
    public boolean revogar(UUID conta,UUID pessoa,UUID sessao,MotivoRevogacao motivo) {
        var agora=Timestamp.from(clock.instant());
        int changed=jdbc.update("UPDATE sessoes SET revogado_em=GREATEST(?,renovado_em),motivo_revogacao=? WHERE id=? AND conta_id=? AND revogado_em IS NULL",agora,motivo.name(),sessao,conta);
        if(changed==0) {return false;}
        jdbc.update("UPDATE refresh_tokens SET revogado_em=GREATEST(?,emitido_em,consumido_em) WHERE sessao_id=? AND revogado_em IS NULL",agora,sessao);
        auditoria.registrar(conta,pessoa,sessao,EventoSessao.REVOGACAO,"CONCLUIDA",motivo.name());return true;
    }
    @Transactional(propagation=Propagation.MANDATORY)
    public void revogarTodas(UUID conta,UUID pessoa,MotivoRevogacao motivo,boolean fence) {
        if(fence) {jdbc.update("UPDATE contas SET versao=versao+1,alterado_em=? WHERE id=?",Timestamp.from(clock.instant()),conta);}
        var ids=jdbc.queryForList("SELECT id FROM sessoes WHERE conta_id=? AND revogado_em IS NULL ORDER BY id FOR UPDATE",UUID.class,conta);
        for(var id:ids) {revogar(conta,pessoa,id,motivo);}
        if(fence) {auditoria.registrar(conta,pessoa,null,EventoSessao.REVOGACAO_GLOBAL,"CONCLUIDA",motivo.name());}
    }
    @Transactional(propagation=Propagation.MANDATORY)
    public void revogarPessoa(UUID pessoa,MotivoRevogacao motivo) {
        var contas=jdbc.queryForList("SELECT id FROM contas WHERE pessoa_id=? FOR UPDATE",UUID.class,pessoa);
        for(var conta:contas) {revogarTodas(conta,pessoa,motivo,false);}
    }
}
