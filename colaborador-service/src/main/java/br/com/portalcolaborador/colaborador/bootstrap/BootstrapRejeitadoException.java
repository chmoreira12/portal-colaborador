package br.com.portalcolaborador.colaborador.bootstrap;
public class BootstrapRejeitadoException extends RuntimeException {
    public enum Codigo { CONFIGURACAO_INVALIDA, OPERACAO_DIVERGENTE, ORGANIZACAO_INICIALIZADA, GERENTE_PREEXISTENTE, FALHA_INFRAESTRUTURA }
    private final Codigo codigo;
    public BootstrapRejeitadoException(Codigo codigo) { super(codigo.name());this.codigo=codigo; }
    public Codigo codigo() { return codigo; }
}
