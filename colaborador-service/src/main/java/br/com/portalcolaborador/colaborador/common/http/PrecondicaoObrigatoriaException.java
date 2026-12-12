package br.com.portalcolaborador.colaborador.common.http;
public class PrecondicaoObrigatoriaException extends RuntimeException {
    @java.io.Serial private static final long serialVersionUID = 1L;
    public PrecondicaoObrigatoriaException() { super("A versão esperada é obrigatória."); }
}
