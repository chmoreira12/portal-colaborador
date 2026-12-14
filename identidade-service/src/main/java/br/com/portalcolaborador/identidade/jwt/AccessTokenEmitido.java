package br.com.portalcolaborador.identidade.jwt;
import java.time.Instant;
/** Material interno; somente a futura resposta autorizada pode extrair o valor. */
@com.fasterxml.jackson.annotation.JsonIgnoreType
public final class AccessTokenEmitido {
    @com.fasterxml.jackson.annotation.JsonIgnore
    private final String valor;private final Instant expiraEm;
    AccessTokenEmitido(String valor,Instant expiraEm) {this.valor=valor;this.expiraEm=expiraEm;}
    @com.fasterxml.jackson.annotation.JsonIgnore public String valor() { return valor; }
    public Instant expiraEm() { return expiraEm; }
    @Override public String toString() { return "ACCESS_TOKEN_PROTEGIDO"; }
}
