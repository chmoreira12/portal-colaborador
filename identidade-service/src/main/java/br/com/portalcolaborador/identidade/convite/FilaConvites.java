package br.com.portalcolaborador.identidade.convite;
import java.time.*;
import java.util.*;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.*;
import br.com.portalcolaborador.identidade.conta.ProtecaoPessoa;
@Service
public class FilaConvites {
    private final MetricasConvites metrics;
    private final JdbcTemplate jdbc;private final Clock clock;private final ProtecaoPessoa protecao;
    private final ConfiguracaoConvites.Parametros config;
    public FilaConvites(JdbcTemplate jdbc,Clock clock,ProtecaoPessoa protecao,ConfiguracaoConvites.ConfiguracaoValidada config,MetricasConvites metrics) {
        this.metrics=metrics;this.jdbc=jdbc;this.clock=clock;this.protecao=protecao;this.config=config.parametros();
    }
    private java.sql.Timestamp agora() { return java.sql.Timestamp.from(clock.instant()); }
    @Transactional(timeout=10)
    public Optional<Lease> adquirir() {
        var now=agora();
        int esgotadas=jdbc.update("UPDATE notificacoes_convite SET estado='FALHA',cifra=NULL,nonce=NULL,lease_id=NULL,lease_ate=NULL,ultimo_codigo='TENTATIVAS_ESGOTADAS' WHERE id IN (SELECT id FROM notificacoes_convite WHERE estado='ENVIANDO' AND lease_ate<=? AND tentativas>=4 ORDER BY lease_ate,id LIMIT ? FOR UPDATE SKIP LOCKED)",now,config.getLote());
        if(esgotadas>0) { metrics.falhasDefinitivas(esgotadas); }
        var ids=jdbc.queryForList("SELECT id FROM notificacoes_convite WHERE tentativas<4 AND ((estado='PENDENTE' AND proxima_em<=?) OR (estado='ENVIANDO' AND lease_ate<=?)) ORDER BY criada_em,id LIMIT 1 FOR UPDATE SKIP LOCKED",UUID.class,now,now);
        if(ids.isEmpty()) { return Optional.empty(); }
        var id=ids.getFirst();var token=UUID.randomUUID();
        jdbc.update("UPDATE notificacoes_convite SET estado='ENVIANDO',lease_id=?,lease_ate=?,tentativas=tentativas+1 WHERE id=?",token,java.sql.Timestamp.from(clock.instant().plusSeconds(config.getLease())),id);
        int attempts=Objects.requireNonNull(jdbc.queryForObject("SELECT tentativas FROM notificacoes_convite WHERE id=?",Integer.class,id));
        if(attempts>1) { metrics.retentativa(); }
        return Optional.of(new Lease(id,token,attempts));
    }
    @Transactional(timeout=10)
    public Optional<Envio> preparar(Lease lease) {
        var people=jdbc.queryForList("SELECT c.pessoa_id FROM contas c JOIN notificacoes_convite n ON n.conta_id=c.id WHERE n.id=?",UUID.class,lease.id());
        if(people.isEmpty()) { return Optional.empty(); }protecao.bloquear(people.getFirst());
        var values=jdbc.query("SELECT n.*,c.email_corporativo,c.estado_ativacao,c.situacao_cadastral,t.estado AS token_estado,t.expira_em,t.token_hash FROM notificacoes_convite n JOIN contas c ON c.id=n.conta_id JOIN tokens_ativacao t ON t.id=n.token_id WHERE n.id=? AND n.lease_id=? AND n.estado='ENVIANDO' AND n.lease_ate>?",
            (rs,row)->new Envio(rs.getObject("id",UUID.class),rs.getObject("conta_id",UUID.class),rs.getObject("token_id",UUID.class),rs.getString("email_corporativo"),rs.getString("token_hash"),
                new CriptografiaConvites.Material(rs.getBytes("cifra"),rs.getBytes("nonce"),rs.getString("versao_chave")),
                rs.getString("estado_ativacao").equals("PENDENTE_ATIVACAO") && rs.getString("situacao_cadastral").equals("ATIVO")
                && rs.getString("token_estado").equals("ATIVO") && rs.getTimestamp("expira_em").toInstant().isAfter(clock.instant())
                && EmissorConvites.hashEmail(rs.getString("email_corporativo")).equals(rs.getString("destinatario_hash"))),lease.id(),lease.token(),agora());
        if(values.isEmpty()) { return Optional.empty(); }
        var envio=values.getFirst();
        if(!envio.elegivel || protecao.possuiRestricoes(people.getFirst())) {
            jdbc.update("UPDATE notificacoes_convite SET estado='CANCELADO',cifra=NULL,nonce=NULL,lease_id=NULL,lease_ate=NULL,ultimo_codigo='CONVITE_INELEGIVEL' WHERE id=? AND lease_id=?",lease.id(),lease.token());
            return Optional.empty();
        }
        return Optional.of(envio);
    }
    public boolean leaseValido(Lease lease) {
        return Boolean.TRUE.equals(jdbc.queryForObject("SELECT EXISTS(SELECT 1 FROM notificacoes_convite WHERE id=? AND lease_id=? AND estado='ENVIANDO' AND lease_ate>?)",Boolean.class,lease.id(),lease.token(),java.sql.Timestamp.from(clock.instant().plusMillis(config.getTimeoutSmtp()*3L+5000))));
    }
    @Transactional(timeout=10)
    public void confirmar(Lease lease) {
        int count=jdbc.update("UPDATE notificacoes_convite SET estado='ENVIADO',enviada_em=?,cifra=NULL,nonce=NULL,lease_id=NULL,lease_ate=NULL,ultimo_codigo=NULL WHERE id=? AND lease_id=? AND estado='ENVIANDO' AND lease_ate>?",agora(),lease.id(),lease.token(),agora());
        if(count!=1) { throw new IllegalStateException("LEASE_NOTIFICACAO_PERDIDO"); }
        metrics.enviado();
    }
    @Transactional(timeout=10)
    public void falhar(Lease lease,boolean permanente,String codigo) {
        boolean terminal=permanente || lease.tentativa()>=4;
        long delay=Math.min(60,config.getBackoff()*(1L<<(lease.tentativa()-1)));
        int changed=jdbc.update("UPDATE notificacoes_convite SET estado=?,cifra=CASE WHEN ? THEN NULL ELSE cifra END,nonce=CASE WHEN ? THEN NULL ELSE nonce END,lease_id=NULL,lease_ate=NULL,proxima_em=?,ultimo_codigo=? WHERE id=? AND lease_id=? AND estado='ENVIANDO' AND lease_ate>?",
            terminal?"FALHA":"PENDENTE",terminal,terminal,java.sql.Timestamp.from(clock.instant().plusSeconds(delay)),codigo,lease.id(),lease.token(),agora());
        if(changed>0 && terminal) { metrics.falhaDefinitiva(); }
    }
    @Transactional(timeout=10)
    public boolean expirarUma() {
        var pessoas=jdbc.queryForList("SELECT c.pessoa_id FROM contas c JOIN tokens_ativacao t ON t.conta_id=c.id WHERE t.estado='ATIVO' AND t.expira_em<=? ORDER BY t.expira_em,t.id LIMIT 1",UUID.class,agora());
        if(pessoas.isEmpty()) { return false; }protecao.bloquear(pessoas.getFirst());
        var tokens=jdbc.queryForList("UPDATE tokens_ativacao SET estado='EXPIRADO',encerrado_em=? WHERE conta_id IN (SELECT id FROM contas WHERE pessoa_id=?) AND estado='ATIVO' AND expira_em<=? RETURNING id",UUID.class,agora(),pessoas.getFirst(),agora());
        for(var id:tokens) { jdbc.update("UPDATE notificacoes_convite SET estado='CANCELADO',cifra=NULL,nonce=NULL,lease_id=NULL,lease_ate=NULL WHERE token_id=? AND estado IN ('PENDENTE','ENVIANDO')",id); }
        return true;
    }
    public record Lease(UUID id,UUID token,int tentativa) { }
    /** Nunca serializar ou registrar este objeto; token original só existe na camada de envio. */
    public static final class Envio {
        final UUID id,conta,convite;final String email,hash;final CriptografiaConvites.Material material;final boolean elegivel;
        Envio(UUID id,UUID conta,UUID convite,String email,String hash,CriptografiaConvites.Material material,boolean elegivel) {
            this.id=id;this.conta=conta;this.convite=convite;this.email=email;this.hash=hash;this.material=material;this.elegivel=elegivel;
        }
    }
}
