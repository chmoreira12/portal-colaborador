package br.com.portalcolaborador.colaborador.common.http;
public class EntradaHttpInvalidaException extends RuntimeException {
    @java.io.Serial private static final long serialVersionUID = 1L;
    public EntradaHttpInvalidaException() { super("Parâmetros HTTP inválidos."); }
}
