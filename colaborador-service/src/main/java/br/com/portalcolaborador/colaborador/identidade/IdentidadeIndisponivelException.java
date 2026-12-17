package br.com.portalcolaborador.colaborador.identidade;
public class IdentidadeIndisponivelException extends RuntimeException {
    public enum Motivo { INTEGRACAO,COMUNICACAO,CREDENCIAL_SERVICO,CONTRATO,TIMEOUT,CIRCUITO_ABERTO,SATURACAO,TOKEN_SERVICO }
    private final Motivo motivo;
    public IdentidadeIndisponivelException(){this(Motivo.INTEGRACAO);}
    public IdentidadeIndisponivelException(Motivo motivo){super("VALIDACAO_IDENTIDADE_INDISPONIVEL");this.motivo=motivo;}
    public Motivo motivo(){return motivo;}
}
