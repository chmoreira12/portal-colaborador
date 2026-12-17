package br.com.portalcolaborador.security.common;

import java.time.*;
import java.util.*;
import org.springframework.security.oauth2.core.*;
import org.springframework.security.oauth2.jwt.*;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationConverter;
import org.springframework.security.core.authority.SimpleGrantedAuthority;

/** Perfil do emissor M04.01; não consulta nem autoriza a sessão. */
public final class PerfilJwtUsuario implements OAuth2TokenValidator<Jwt> {
    private final String audiencia;
    private final Duration duracao;
    private final Clock clock;
    private final Set<String> bloqueadas;
    public PerfilJwtUsuario(String audiencia,Duration duracao,Clock clock,Set<String> bloqueadas) {
        this.audiencia=audiencia;this.duracao=duracao;this.clock=clock;this.bloqueadas=Set.copyOf(bloqueadas);
    }
    @Override public OAuth2TokenValidatorResult validate(Jwt token) {
        try {
            var issued=token.getIssuedAt();var expiry=token.getExpiresAt();var nbf=token.getNotBefore();
            boolean valid=uuid(token.getClaim("sub")) && uuid(token.getClaim("sid")) && uuid(token.getClaim("jti"))
                && token.getAudience().equals(List.of(audiencia)) && papelValido(token)
                && issued!=null && expiry!=null && expiry.isAfter(issued) && !expiry.isAfter(issued.plus(duracao))
                && !issued.isAfter(clock.instant().plusSeconds(30)) && (nbf==null || !nbf.isAfter(expiry))
                && token.getHeaders().get("kid") instanceof String kid && kid.matches("[A-Za-z0-9_-]{1,64}") && !bloqueadas.contains(kid)
                && !perfilServico(token);
            if(valid){return OAuth2TokenValidatorResult.success();}
        }catch(RuntimeException invalid){ /* Claims não confiáveis: não propagar conteúdo. */ }
        return OAuth2TokenValidatorResult.failure(new OAuth2Error("invalid_token","TOKEN_USUARIO_INVALIDO",null));
    }
    private static boolean perfilServico(Jwt token) {
        return token.hasClaim("token_use") || token.hasClaim("client_id") || token.hasClaim("client_rev") || token.hasClaim("scope") || token.hasClaim("scp");
    }
    private static boolean uuid(Object value) {
        return value instanceof String text && UUID.fromString(text).toString().equals(text);
    }
    private static boolean papelValido(Jwt token) {
        Object roles=token.getClaim("roles");return roles instanceof List<?> list && list.size()==1
            && ("GERENTE".equals(list.getFirst()) || "COLABORADOR".equals(list.getFirst()));
    }
    public static JwtAuthenticationConverter authorities() {
        var converter=new JwtAuthenticationConverter();
        converter.setJwtGrantedAuthoritiesConverter(token->{
            if(!papelValido(token) || perfilServico(token)){throw new BadJwtException("TOKEN_USUARIO_INVALIDO");}
            return List.of(new SimpleGrantedAuthority("ROLE_"+token.getClaimAsStringList("roles").getFirst()));
        });return converter;
    }
    public static void configurar(NimbusJwtDecoder decoder,String issuer,String audience,Duration duracao,Clock clock,Set<String> bloqueadas) {
        var tempo=new JwtTimestampValidator(Duration.ofSeconds(30));tempo.setClock(clock);
        decoder.setJwtValidator(new DelegatingOAuth2TokenValidator<>(new JwtTypeValidator("at+jwt"),tempo,
            new JwtIssuerValidator(issuer),new PerfilJwtUsuario(audience,duracao,clock,bloqueadas)));
    }
}
