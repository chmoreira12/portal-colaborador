package br.com.portalcolaborador.identidade.jwt;

import java.time.*;
import java.time.temporal.ChronoUnit;
import java.util.*;
import org.springframework.security.oauth2.jose.jws.SignatureAlgorithm;
import org.springframework.security.oauth2.jwt.*;
import org.springframework.stereotype.Component;
import br.com.portalcolaborador.identidade.conta.Papel;

@Component
public class EmissorAccessToken {
    private final JwtEncoder encoder;private final ChavesAssinatura chaves;private final PoliticaTokens politica;private final Clock clock;
    public EmissorAccessToken(JwtEncoder encoder,ChavesAssinatura chaves,PoliticaTokens politica,Clock clock) {
        this.encoder=encoder;this.chaves=chaves;this.politica=politica;this.clock=clock;
    }
    /** Chamador interno deve fornecer exclusivamente dados relidos no banco sob proteção transacional. */
    public AccessTokenEmitido emitir(UUID pessoa,UUID sessao,Papel papel,Instant inatividade,Instant absoluta) {
        var now=clock.instant().truncatedTo(ChronoUnit.SECONDS);
        var expiry=Collections.min(List.of(now.plus(politica.acesso()),inatividade,absoluta)).truncatedTo(ChronoUnit.SECONDS);
        if(pessoa==null || sessao==null || papel==null || !expiry.isAfter(now)) { throw new JwtEncodingException("CONTEXTO_ASSINATURA_INVALIDO"); }
        var claims=JwtClaimsSet.builder().issuer(politica.emissor()).audience(List.of(politica.audiencia()))
            .subject(pessoa.toString()).issuedAt(now).expiresAt(expiry).id(UUID.randomUUID().toString())
            .claim("sid",sessao.toString()).claim("roles",List.of(papel.name())).build();
        var header=JwsHeader.with(SignatureAlgorithm.RS256).keyId(chaves.kid()).type("at+jwt").build();
        var jwt=encoder.encode(JwtEncoderParameters.from(header,claims));
        return new AccessTokenEmitido(jwt.getTokenValue(),expiry);
    }
}
