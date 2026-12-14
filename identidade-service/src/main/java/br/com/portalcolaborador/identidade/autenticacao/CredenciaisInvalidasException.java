package br.com.portalcolaborador.identidade.autenticacao;
public class CredenciaisInvalidasException extends RuntimeException {
    public CredenciaisInvalidasException() { super("AUTENTICACAO_INVALIDA"); }
}
