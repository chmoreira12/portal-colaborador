package br.com.portalcolaborador.security.common;
public final class SessaoUsuarioInvalidaException extends org.springframework.security.oauth2.server.resource.InvalidBearerTokenException {
    public SessaoUsuarioInvalidaException(){super("AUTENTICACAO_INVALIDA");}
}
