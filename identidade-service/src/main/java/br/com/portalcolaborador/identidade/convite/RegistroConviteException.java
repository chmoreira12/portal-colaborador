package br.com.portalcolaborador.identidade.convite;
/** Falha interna de persistência, não violação do contrato do evento; não transportar SQL/causa. */
public class RegistroConviteException extends org.springframework.dao.DataIntegrityViolationException {
    public RegistroConviteException() { super("REGISTRO_CONVITE_INDISPONIVEL"); }
}
