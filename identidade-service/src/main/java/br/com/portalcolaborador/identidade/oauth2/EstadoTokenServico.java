package br.com.portalcolaborador.identidade.oauth2;
import java.time.*;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;
@Component
public class EstadoTokenServico {
    private final JdbcTemplate jdbc;private final Clock clock;
    public EstadoTokenServico(JdbcTemplate jdbc,Clock clock) {this.jdbc=jdbc;this.clock=clock;}
    @Transactional(readOnly=true,timeout=5)
    public boolean atual(Jwt jwt) {
        return jdbc.query("SELECT revisao,habilitado,client_secret_expires_at FROM oauth2_registered_client WHERE client_id=?",rs->{
            if(!rs.next()) {return false;}var expiry=rs.getTimestamp(3);
            return rs.getBoolean(2) && rs.getLong(1)==((Number)jwt.getClaim("client_rev")).longValue()
                && (expiry==null || clock.instant().isBefore(expiry.toInstant()));
        },jwt.getSubject());
    }
}
