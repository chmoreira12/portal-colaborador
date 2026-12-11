package br.com.portalcolaborador.colaborador.pessoa.exception;
public class PessoaNaoEncontradaException extends RuntimeException {
    @java.io.Serial private static final long serialVersionUID = 1L;
    public PessoaNaoEncontradaException() { super("Pessoa não encontrada."); }
}
