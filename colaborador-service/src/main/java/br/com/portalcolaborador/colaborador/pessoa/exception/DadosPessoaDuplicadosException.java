package br.com.portalcolaborador.colaborador.pessoa.exception;
public class DadosPessoaDuplicadosException extends RuntimeException {
    @java.io.Serial private static final long serialVersionUID = 1L;
    private final String codigo;
    public DadosPessoaDuplicadosException(String codigo) { this(codigo, null); }
    public DadosPessoaDuplicadosException(String codigo, Throwable cause) {
        super("Já existe cadastro com um dos identificadores informados.", cause);
        this.codigo = codigo;
    }
    public String getCodigo() { return codigo; }
}
