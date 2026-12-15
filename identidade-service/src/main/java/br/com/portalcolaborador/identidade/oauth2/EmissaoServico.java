package br.com.portalcolaborador.identidade.oauth2;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.core.Authentication;
import org.springframework.security.oauth2.core.*;
import org.springframework.security.oauth2.server.authorization.authentication.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.*;
@Service
public class EmissaoServico {
    private final JdbcTemplate jdbc;
    public EmissaoServico(JdbcTemplate jdbc) {this.jdbc=jdbc;}
    @Transactional(isolation=Isolation.READ_COMMITTED,timeout=5)
    public Authentication emitir(OAuth2ClientCredentialsAuthenticationToken request,OAuth2ClientCredentialsAuthenticationProvider provider) {
        var principal=(OAuth2ClientAuthenticationToken)request.getPrincipal();var client=principal.getRegisteredClient();
        Long proof=client.getClientSettings().getSetting(ClientesServico.REVISAO);
        boolean current=Boolean.TRUE.equals(jdbc.query("SELECT revisao,habilitado,client_secret_expires_at FROM oauth2_registered_client WHERE id=? FOR UPDATE",rs->{
            if(!rs.next()) {return false;}var expiry=rs.getTimestamp(3);
            return proof!=null && rs.getLong(1)==proof && rs.getBoolean(2) && (expiry==null || expiry.toInstant().isAfter(java.time.Instant.now()));
        },client.getId()));
        if(!current) {throw new OAuth2AuthenticationException(new OAuth2Error("invalid_client"));}
        return provider.authenticate(request); // Framework assina localmente; retorno atravessa o commit antes do filtro HTTP.
    }
}
