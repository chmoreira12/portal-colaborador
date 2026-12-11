package br.com.portalcolaborador.colaborador.pessoa.exception;
public class DominioCorporativoInvalidoException extends RuntimeException {
    @java.io.Serial private static final long serialVersionUID = 1L;
    public DominioCorporativoInvalidoException() { super("Domínio corporativo não permitido."); }
}
