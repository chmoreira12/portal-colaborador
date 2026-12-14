package br.com.portalcolaborador.identidade.continuidade;

import java.util.UUID;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
public class GerentesAptos {
    private static final String FROM = """
        FROM contas c JOIN credenciais cr ON cr.conta_id=c.id
        WHERE c.papel='GERENTE' AND c.estado_ativacao='ATIVA' AND c.situacao_cadastral='ATIVO'
          AND NOT EXISTS (SELECT 1 FROM restricoes_pessoa r WHERE r.pessoa_id=c.pessoa_id)
          AND NOT EXISTS (SELECT 1 FROM quarentenas_pessoa q WHERE q.pessoa_id=c.pessoa_id AND q.estado<>'RESOLVIDA')
        """;
    private final JdbcTemplate jdbc;
    public GerentesAptos(JdbcTemplate jdbc) { this.jdbc=jdbc; }
    /** Observação no primário; decisões exigem ControleAdministrativo na mesma transação. */
    @Transactional(readOnly=true)
    public long quantidade() { return jdbc.queryForObject("SELECT count(*) "+FROM,Long.class); }
    @Transactional(readOnly=true)
    public boolean pessoa(UUID pessoa) { return Boolean.TRUE.equals(jdbc.queryForObject("SELECT EXISTS(SELECT 1 "+FROM+" AND c.pessoa_id=?)",Boolean.class,pessoa)); }
}
