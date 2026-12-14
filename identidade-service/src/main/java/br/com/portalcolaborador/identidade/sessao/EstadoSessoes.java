package br.com.portalcolaborador.identidade.sessao;

import java.sql.Timestamp;
import java.time.Instant;
import java.util.*;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.*;
import br.com.portalcolaborador.identidade.conta.Papel;
import br.com.portalcolaborador.identidade.autenticacao.CredenciaisInvalidasException;

@Repository
public class EstadoSessoes {
    private final JdbcTemplate jdbc;
    public EstadoSessoes(JdbcTemplate jdbc) {this.jdbc=jdbc;}
    public Optional<UUID> pessoa(UUID conta) {return jdbc.queryForList("SELECT pessoa_id FROM contas WHERE id=?",UUID.class,conta).stream().findFirst();}
    public Optional<Pista> pista(String hash) {
        return jdbc.query("SELECT s.conta_id,c.pessoa_id,s.id FROM refresh_tokens t JOIN sessoes s ON s.id=t.sessao_id JOIN contas c ON c.id=s.conta_id WHERE t.token_hash=?",
            (rs,row)->new Pista(rs.getObject(1,UUID.class),rs.getObject(2,UUID.class),rs.getObject(3,UUID.class)),hash).stream().findFirst();
    }
    @Transactional(propagation=Propagation.MANDATORY)
    public ContaAtual bloquearConta(UUID conta) {
        var result=jdbc.query("""
            SELECT c.*,EXISTS(SELECT 1 FROM restricoes_pessoa r WHERE r.pessoa_id=c.pessoa_id)
                OR EXISTS(SELECT 1 FROM quarentenas_pessoa q WHERE q.pessoa_id=c.pessoa_id AND q.estado<>'RESOLVIDA') AS impedida
            FROM contas c WHERE c.id=? FOR UPDATE OF c
            """,(rs,row)->new ContaAtual(rs.getObject("id",UUID.class),rs.getObject("pessoa_id",UUID.class),Papel.valueOf(rs.getString("papel")),
                rs.getLong("versao"),null,"ATIVA".equals(rs.getString("estado_ativacao")) && "ATIVO".equals(rs.getString("situacao_cadastral")) && !rs.getBoolean("impedida")),conta);
        if(result.isEmpty()) {throw new CredenciaisInvalidasException();}
        var c=result.getFirst();var versions=jdbc.queryForList("SELECT versao FROM credenciais WHERE conta_id=? FOR UPDATE",Long.class,conta);
        Long version=versions.isEmpty()?null:versions.getFirst();
        return new ContaAtual(c.contaId(),c.pessoaId(),c.papel(),c.versao(),version,c.elegivel() && version!=null);
    }
    @Transactional(propagation=Propagation.MANDATORY)
    public SessaoAtual bloquearSessao(UUID conta,UUID id) {
        var result=jdbc.query("SELECT * FROM sessoes WHERE id=? AND conta_id=? FOR UPDATE",(rs,row)->new SessaoAtual(
            new SessaoPersistida(rs.getObject("id",UUID.class),rs.getObject("conta_id",UUID.class),rs.getTimestamp("criado_em").toInstant(),rs.getTimestamp("renovado_em").toInstant(),
                rs.getTimestamp("expira_inatividade_em").toInstant(),rs.getTimestamp("expira_absoluta_em").toInstant(),instant(rs.getTimestamp("revogado_em")),rs.getString("motivo_revogacao")),rs.getObject("versao_credencial",Long.class)),id,conta);
        if(result.isEmpty()) {throw new CredenciaisInvalidasException();}return result.getFirst();
    }
    @Transactional(propagation=Propagation.MANDATORY)
    public RefreshTokenPersistido bloquearRefresh(String hash,UUID sessao) {
        var result=jdbc.query("SELECT * FROM refresh_tokens WHERE token_hash=? AND sessao_id=? FOR UPDATE",(rs,row)->new RefreshTokenPersistido(
            rs.getObject("id",UUID.class),rs.getObject("sessao_id",UUID.class),rs.getString("token_hash"),rs.getTimestamp("emitido_em").toInstant(),rs.getTimestamp("expira_em").toInstant(),
            instant(rs.getTimestamp("consumido_em")),instant(rs.getTimestamp("revogado_em"))),hash,sessao);
        if(result.isEmpty()) {throw new CredenciaisInvalidasException();}return result.getFirst();
    }
    @Transactional(propagation=Propagation.MANDATORY)
    public void vincularCredencial(UUID sessao,long versao) {jdbc.update("UPDATE sessoes SET versao_credencial=? WHERE id=?",versao,sessao);}
    @Transactional(propagation=Propagation.MANDATORY)
    public void consumir(UUID token,Instant agora) {
        if(jdbc.update("UPDATE refresh_tokens SET consumido_em=? WHERE id=? AND consumido_em IS NULL AND revogado_em IS NULL",Timestamp.from(agora),token)!=1) {throw new CredenciaisInvalidasException();}
    }
    @Transactional(propagation=Propagation.MANDATORY)
    public void renovar(UUID sessao,Instant agora,Instant inatividade) {jdbc.update("UPDATE sessoes SET renovado_em=?,expira_inatividade_em=? WHERE id=?",Timestamp.from(agora),Timestamp.from(inatividade),sessao);}
    public Optional<SessaoAutorizada> consultar(UUID pessoa,UUID sessao,Instant agora) {
        return jdbc.query("""
            SELECT c.id,c.pessoa_id,c.papel,s.id AS sessao,s.expira_inatividade_em,s.expira_absoluta_em
            FROM sessoes s JOIN contas c ON c.id=s.conta_id JOIN credenciais cr ON cr.conta_id=c.id AND cr.versao=s.versao_credencial
            WHERE s.id=? AND c.pessoa_id=? AND s.revogado_em IS NULL AND s.renovado_em<=? AND s.expira_inatividade_em>? AND s.expira_absoluta_em>?
              AND c.estado_ativacao='ATIVA' AND c.situacao_cadastral='ATIVO'
              AND NOT EXISTS(SELECT 1 FROM restricoes_pessoa r WHERE r.pessoa_id=c.pessoa_id)
              AND NOT EXISTS(SELECT 1 FROM quarentenas_pessoa q WHERE q.pessoa_id=c.pessoa_id AND q.estado<>'RESOLVIDA')
            """,(rs,row)->new SessaoAutorizada(rs.getObject("id",UUID.class),rs.getObject("pessoa_id",UUID.class),rs.getObject("sessao",UUID.class),Papel.valueOf(rs.getString("papel")),
                rs.getTimestamp("expira_inatividade_em").toInstant(),rs.getTimestamp("expira_absoluta_em").toInstant()),sessao,pessoa,Timestamp.from(agora),Timestamp.from(agora),Timestamp.from(agora)).stream().findFirst();
    }
    private static Instant instant(Timestamp value) {return value==null?null:value.toInstant();}
    public record Pista(UUID conta,UUID pessoa,UUID sessao) { }
    public record ContaAtual(UUID contaId,UUID pessoaId,Papel papel,long versao,Long versaoCredencial,boolean elegivel) { }
    public record SessaoAtual(SessaoPersistida dados,Long versaoCredencial) {
        public boolean valida(Instant agora) {return dados.revogadoEm()==null && !agora.isBefore(dados.renovadoEm()) && agora.isBefore(dados.expiraInatividadeEm()) && agora.isBefore(dados.expiraAbsolutaEm());}
    }
}
