package br.com.portalcolaborador.colaborador.pessoa.exception;
public class SetorInativoException extends RuntimeException {
    @java.io.Serial private static final long serialVersionUID = 1L;
    public SetorInativoException() { super("O setor de destino está inativo."); }
}
