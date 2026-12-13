package br.com.portalcolaborador.identidade.recuperacao;
/** Motivos operacionais públicos e seguros; não transportar mensagens de persistência. */
public class RecuperacaoRejeitadaException extends RuntimeException {
    public enum Codigo { QUARENTENA_INEXISTENTE, ORDEM_NAO_RECONCILIAVEL, MATERIAL_INDISPONIVEL, DLT_NAO_CONFIRMADA,
        OPERACAO_DIVERGENTE, SUSPENSAO_DIVERGENTE, SEM_SUSPENSAO, REGISTRO_INDISPONIVEL, IDENTIDADE_AMBIGUA }
    private final Codigo codigo;
    public RecuperacaoRejeitadaException(Codigo codigo) { super("RECUPERACAO_REJEITADA");this.codigo=codigo; }
    public Codigo codigo() { return codigo; }
}
