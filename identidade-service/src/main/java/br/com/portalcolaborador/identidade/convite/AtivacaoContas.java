package br.com.portalcolaborador.identidade.convite;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
@Service
public class AtivacaoContas {
    private final Tokens tokens;private final Senhas senhas;private final JdbcTemplate jdbc;private final TransacaoAtivacao transacao;
    public AtivacaoContas(Tokens tokens,Senhas senhas,JdbcTemplate jdbc,TransacaoAtivacao transacao) { this.tokens=tokens;this.senhas=senhas;this.jdbc=jdbc;this.transacao=transacao; }
    /** Núcleo interno: não cria sessão, JWT, nem libera bloqueios. BCrypt fora da seção crítica. */
    public void ativar(String token,char[] senha) {
        String hash=tokens.hash(token);senhas.validar(senha);
        if(!Boolean.TRUE.equals(jdbc.queryForObject("SELECT EXISTS(SELECT 1 FROM tokens_ativacao WHERE token_hash=?)",Boolean.class,hash))) { throw new ConviteInvalidoException(); }
        String credencial=senhas.codificar(senha);transacao.ativar(hash,credencial);
    }
}
