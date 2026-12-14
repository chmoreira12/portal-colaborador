package br.com.portalcolaborador.identidade.sessao;
import java.time.Instant;
import java.util.UUID;
@com.fasterxml.jackson.annotation.JsonIgnoreType
public final class EmissaoSessao {
    private final UUID sessaoId;@com.fasterxml.jackson.annotation.JsonIgnore private final String accessToken,refreshToken;private final Instant expiraAccessEm,expiraRefreshEm;
    EmissaoSessao(UUID sessao,String access,String refresh,Instant accessExpiry,Instant refreshExpiry) {sessaoId=sessao;accessToken=access;refreshToken=refresh;expiraAccessEm=accessExpiry;expiraRefreshEm=refreshExpiry;}
    public UUID sessaoId() {return sessaoId;}
    @com.fasterxml.jackson.annotation.JsonIgnore public String accessToken() {return accessToken;}
    @com.fasterxml.jackson.annotation.JsonIgnore public String refreshToken() {return refreshToken;}
    public Instant expiraAccessEm() {return expiraAccessEm;}
    public Instant expiraRefreshEm() {return expiraRefreshEm;}
    @Override public String toString() {return "EMISSAO_PROTEGIDA";}
}
