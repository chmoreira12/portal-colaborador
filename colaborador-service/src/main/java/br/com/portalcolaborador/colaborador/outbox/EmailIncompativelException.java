package br.com.portalcolaborador.colaborador.outbox;
public class EmailIncompativelException extends RuntimeException {
    public EmailIncompativelException() { super("E-mail incompatível com o contrato de cadastro."); }
}
