package br.com.portalcolaborador.identidade.inbox;
public class IntegridadeEventoException extends RuntimeException {
    public enum Motivo { CONTRATO_INVALIDO, CHAVE_INVALIDA, INBOX_DIVERGENTE, CONTA_DIVERGENTE, VERSAO_NAO_APLICAVEL, QUARENTENA_ATIVA }
    private final Motivo motivo;
    public IntegridadeEventoException(Motivo motivo) { super("Falha de integridade no evento.");this.motivo=java.util.Objects.requireNonNull(motivo); }
    public Motivo getMotivo() { return motivo; }
}
