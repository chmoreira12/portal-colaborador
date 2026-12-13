package br.com.portalcolaborador.identidade.recuperacao;
import java.util.UUID;
public record PedidoRecuperacao(UUID operacaoId,String responsavel,Motivo motivo) {
    public enum Motivo { INFRAESTRUTURA_RESTAURADA, CONTRATO_CORRIGIDO, ANALISE_CONCLUIDA }
    public PedidoRecuperacao {
        if(operacaoId==null || responsavel==null || !responsavel.matches("[A-Za-z0-9][A-Za-z0-9@._:/+=-]{0,119}") || motivo==null) {
            throw new IllegalArgumentException("PEDIDO_RECUPERACAO_INVALIDO");
        }
    }
}
