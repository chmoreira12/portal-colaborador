package br.com.portalcolaborador.colaborador.pessoa.exception;
public class VersaoPessoaDesatualizadaException extends RuntimeException {
    @java.io.Serial private static final long serialVersionUID = 1L;
    public VersaoPessoaDesatualizadaException() { this(null); }
    public VersaoPessoaDesatualizadaException(Throwable cause) { super("A versão informada não corresponde à versão atual da pessoa.", cause); }
}
