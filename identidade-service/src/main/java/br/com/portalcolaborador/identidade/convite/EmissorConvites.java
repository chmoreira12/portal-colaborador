package br.com.portalcolaborador.identidade.convite;
import java.time.*;
import java.util.*;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.*;
import br.com.portalcolaborador.identidade.conta.ProtecaoPessoa;
@Service
public class EmissorConvites {
    private final JdbcTemplate jdbc;private final ProtecaoPessoa protecao;private final Tokens tokens;
    private final CriptografiaConvites crypto;private final Clock clock;private final AuditoriaConvites auditoria;
    public EmissorConvites(JdbcTemplate jdbc,ProtecaoPessoa protecao,Tokens tokens,CriptografiaConvites crypto,Clock clock,AuditoriaConvites auditoria) {
        this.jdbc=jdbc;this.protecao=protecao;this.tokens=tokens;this.crypto=crypto;this.clock=clock;this.auditoria=auditoria;
    }
    @Transactional(propagation=Propagation.MANDATORY)
    public void iniciar(UUID pessoa) { emitir(pessoa,false); }
    @Transactional(isolation=Isolation.READ_COMMITTED,timeout=10)
    public void reenviar(String email) {
        if(email==null || email.length()>254) { return; }
        var pessoas=jdbc.queryForList("SELECT pessoa_id FROM contas WHERE email_corporativo=?",UUID.class,email.trim().toLowerCase(Locale.ROOT));
        if(!pessoas.isEmpty()) { emitir(pessoas.getFirst(),true); }
    }
    private void emitir(UUID pessoa,boolean reemissao) {
        try { persistirEmissao(pessoa,reemissao); }
        catch(org.springframework.dao.DataIntegrityViolationException ex) { throw new RegistroConviteException(); }
    }
    private void persistirEmissao(UUID pessoa,boolean reemissao) {
        protecao.bloquear(pessoa);
        var contas=jdbc.queryForList("SELECT id FROM contas WHERE pessoa_id=? AND estado_ativacao='PENDENTE_ATIVACAO' AND situacao_cadastral='ATIVO'",UUID.class,pessoa);
        if(contas.isEmpty() || protecao.possuiRestricoes(pessoa)) { return; }
        var conta=contas.getFirst();var instant=clock.instant();var now=java.sql.Timestamp.from(instant);
        if(!reemissao && Boolean.TRUE.equals(jdbc.queryForObject("SELECT EXISTS(SELECT 1 FROM tokens_ativacao WHERE conta_id=? AND estado='ATIVO' AND expira_em>?)",Boolean.class,conta,now))) { return; }
        revogar(conta,now);
        var token=tokens.gerar();var convite=UUID.randomUUID();var id=UUID.randomUUID();var material=crypto.cifrar(token.valor(),id,conta,convite);
        jdbc.update("INSERT INTO tokens_ativacao(id,conta_id,finalidade,token_hash,estado,criado_em,expira_em) VALUES (?,?,'ATIVACAO',?,'ATIVO',?,?)",
            convite,conta,token.hash(),now,java.sql.Timestamp.from(instant.plus(Duration.ofHours(24))));
        jdbc.update("INSERT INTO notificacoes_convite(id,conta_id,token_id,estado,cifra,nonce,versao_chave,destinatario_hash,proxima_em,criada_em) SELECT ?,?,?,'PENDENTE',?,?,?,?,?,? FROM contas WHERE id=?",
            id,conta,convite,material.cifra(),material.nonce(),material.versao(),hashEmail(jdbc.queryForObject("SELECT email_corporativo FROM contas WHERE id=?",String.class,conta)),now,now,conta);
        auditoria.registrar(conta,reemissao?"REEMISSAO":"EMISSAO");
    }
    private void revogar(UUID conta,java.sql.Timestamp now) {
        int count=jdbc.update("UPDATE tokens_ativacao SET estado='REVOGADO',encerrado_em=? WHERE conta_id=? AND estado='ATIVO'",now,conta);
        jdbc.update("UPDATE notificacoes_convite SET estado='CANCELADO',cifra=NULL,nonce=NULL,lease_id=NULL,lease_ate=NULL WHERE conta_id=? AND estado IN ('PENDENTE','ENVIANDO')",conta);
        if(count>0) { auditoria.registrar(conta,"REVOGACAO"); }
    }
    static String hashEmail(String email) {
        try { return HexFormat.of().formatHex(java.security.MessageDigest.getInstance("SHA-256").digest(email.getBytes(java.nio.charset.StandardCharsets.UTF_8))); }
        catch(java.security.NoSuchAlgorithmException ex) { throw new IllegalStateException("SHA256_INDISPONIVEL"); }
    }
}
