package br.com.portalcolaborador.identidade.convite;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
@Service
public class AtivacaoContas {
    private final AuditoriaConvites auditoria;
    private final MetricasConvites metrics;
    private final Tokens tokens;private final Senhas senhas;private final JdbcTemplate jdbc;private final TransacaoAtivacao transacao;
    public AtivacaoContas(Tokens tokens,Senhas senhas,JdbcTemplate jdbc,TransacaoAtivacao transacao,MetricasConvites metrics,AuditoriaConvites auditoria) { this.auditoria=auditoria;this.metrics=metrics;this.tokens=tokens;this.senhas=senhas;this.jdbc=jdbc;this.transacao=transacao; }
    /** Núcleo interno: não cria sessão, JWT, nem libera bloqueios. BCrypt fora da seção crítica. */
    @org.springframework.transaction.annotation.Transactional(propagation=org.springframework.transaction.annotation.Propagation.NEVER)
    public void ativar(String token,char[] senha) {
        try {
        String hash=tokens.hash(token);senhas.validar(senha);
        if(!Boolean.TRUE.equals(jdbc.queryForObject("SELECT EXISTS(SELECT 1 FROM tokens_ativacao WHERE token_hash=?)",Boolean.class,hash))) { throw new ConviteInvalidoException(); }
        String credencial=senhas.codificar(senha);transacao.ativar(hash,credencial);
        } catch(RuntimeException ex) {
            metrics.rejeitado();
            var code=ex instanceof ConviteInvalidoException?AuditoriaConvites.Falha.TOKEN_INVALIDO:ex instanceof IllegalArgumentException?AuditoriaConvites.Falha.SENHA_INVALIDA:AuditoriaConvites.Falha.FALHA_INTERNA;
            try {auditoria.rejeitar(code);}
            catch(RuntimeException unavailable) {org.slf4j.LoggerFactory.getLogger(AtivacaoContas.class).warn("AUDITORIA_ATIVACAO_INDISPONIVEL");}
            throw ex;
        }
    }
}
