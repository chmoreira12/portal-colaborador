package br.com.portalcolaborador.colaborador.jwt;
public final class SessaoUsuarioInvalidaException extends org.springframework.security.oauth2.server.resource.InvalidBearerTokenException {
    public SessaoUsuarioInvalidaException(){super("AUTENTICACAO_INVALIDA");}
}
