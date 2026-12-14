package br.com.portalcolaborador.identidade.continuidade;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.*;

@Component
public class ControleAdministrativo {
    private final JdbcTemplate jdbc;
    public ControleAdministrativo(JdbcTemplate jdbc) { this.jdbc=jdbc; }
    @Transactional(propagation=Propagation.MANDATORY)
    public void bloquear() { jdbc.queryForObject("SELECT id FROM controle_administrativo WHERE id=1 FOR UPDATE",Integer.class); }
}
