package br.com.portalcolaborador.colaborador.outbox;
public class EventoInvalidoException extends RuntimeException {
    public EventoInvalidoException() { super("Evento incompatível com o contrato."); }
}
