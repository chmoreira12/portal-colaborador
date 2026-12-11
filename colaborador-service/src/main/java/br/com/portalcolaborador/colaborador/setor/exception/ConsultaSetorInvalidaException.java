package br.com.portalcolaborador.colaborador.setor.exception;

import java.io.Serial;

public class ConsultaSetorInvalidaException extends RuntimeException {

    @Serial
    private static final long serialVersionUID = 1L;

    public ConsultaSetorInvalidaException() {
        super("Parâmetros de consulta de setores inválidos.");
    }
}
