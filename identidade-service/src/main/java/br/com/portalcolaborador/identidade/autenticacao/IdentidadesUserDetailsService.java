package br.com.portalcolaborador.identidade.autenticacao;

import java.util.Locale;
import java.util.UUID;
import org.springframework.dao.DataAccessException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.authentication.InternalAuthenticationServiceException;
import org.springframework.security.core.userdetails.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import br.com.portalcolaborador.identidade.conta.*;

@Service
public class IdentidadesUserDetailsService implements UserDetailsService {
    private final JdbcTemplate jdbc;
    public IdentidadesUserDetailsService(JdbcTemplate jdbc) { this.jdbc=jdbc; }
    @Override @Transactional(readOnly=true)
    public IdentidadeUserDetails loadUserByUsername(String email) {
        if(email==null || email.length()>254) { throw new UsernameNotFoundException("AUTENTICACAO_INVALIDA"); }
        try {
            var users=jdbc.query("""
                SELECT c.*, cr.senha_hash,cr.versao AS versao_credencial,
                  EXISTS(SELECT 1 FROM restricoes_pessoa r WHERE r.pessoa_id=c.pessoa_id) AS restrita,
                  EXISTS(SELECT 1 FROM quarentenas_pessoa q WHERE q.pessoa_id=c.pessoa_id AND q.estado<>'RESOLVIDA') AS quarentena
                FROM contas c JOIN credenciais cr ON cr.conta_id=c.id WHERE c.email_corporativo=?
                """, (rs,row)->new IdentidadeUserDetails(rs.getObject("id",UUID.class),rs.getObject("pessoa_id",UUID.class),
                    Papel.valueOf(rs.getString("papel")),EstadoAtivacao.valueOf(rs.getString("estado_ativacao")),
                    SituacaoCadastral.valueOf(rs.getString("situacao_cadastral")),rs.getBoolean("restrita"),rs.getBoolean("quarentena"),
                    rs.getLong("versao"),rs.getLong("versao_credencial"),rs.getString("senha_hash")), email.trim().toLowerCase(Locale.ROOT));
            if(users.isEmpty()) { throw new UsernameNotFoundException("AUTENTICACAO_INVALIDA"); }
            return users.getFirst();
        } catch(DataAccessException unavailable) { throw new InternalAuthenticationServiceException("AUTENTICACAO_INDISPONIVEL"); }
    }
}
