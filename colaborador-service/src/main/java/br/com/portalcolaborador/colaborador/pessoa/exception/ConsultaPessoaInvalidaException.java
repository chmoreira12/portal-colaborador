package br.com.portalcolaborador.colaborador.pessoa.exception;
public class ConsultaPessoaInvalidaException extends RuntimeException {
    @java.io.Serial private static final long serialVersionUID = 1L;
    public ConsultaPessoaInvalidaException() { super("Parâmetros de consulta inválidos."); }
}
