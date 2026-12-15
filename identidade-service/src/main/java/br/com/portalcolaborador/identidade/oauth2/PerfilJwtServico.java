package br.com.portalcolaborador.identidade.oauth2;
import java.time.*;
import java.util.*;
import org.springframework.security.oauth2.core.*;
import org.springframework.security.oauth2.jwt.*;
public final class PerfilJwtServico implements OAuth2TokenValidator<Jwt> {
    private final String audiencia;private final Clock clock;
    public PerfilJwtServico(String audiencia,Clock clock) {this.audiencia=audiencia;this.clock=clock;}
    @Override public OAuth2TokenValidatorResult validate(Jwt token) {
        try {
            var rev=token.getClaim("client_rev");var issued=token.getIssuedAt();var expiry=token.getExpiresAt();
            boolean valid="service".equals(token.getClaimAsString("token_use")) && token.getAudience().equals(List.of(audiencia))
                && token.getSubject().matches("[a-z][a-z0-9-]{0,99}") && token.getSubject().equals(token.getClaimAsString("client_id"))
                && (rev instanceof Long || rev instanceof Integer) && ((Number)rev).longValue()>0
                && UUID.fromString(token.getId()).toString().equals(token.getId())
                && issued!=null && expiry!=null && expiry.isAfter(issued) && !expiry.isAfter(issued.plusSeconds(300))
                && !issued.isAfter(clock.instant().plusSeconds(30)) && !token.hasClaim("sid") && !token.hasClaim("roles")
                && token.getHeaders().get("kid") instanceof String kid && kid.matches("[A-Za-z0-9_-]{1,64}")
                && token.getClaimAsString("scope")!=null && !token.getClaimAsString("scope").isBlank();
            if(valid) {return OAuth2TokenValidatorResult.success();}
        } catch(RuntimeException invalid) { /* Token não confiável: rejeitar sem propagar valores. */ }
        return OAuth2TokenValidatorResult.failure(new OAuth2Error("invalid_token","CREDENCIAL_SERVICO_INVALIDA",null));
    }
}
