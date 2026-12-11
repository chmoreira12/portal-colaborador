package br.com.portalcolaborador.colaborador.setor.exception;

import java.io.Serial;

public class VersaoDesatualizadaException extends RuntimeException {

    @Serial
    private static final long serialVersionUID = 1L;

    public VersaoDesatualizadaException() {
        this(null);
    }

    public VersaoDesatualizadaException(Throwable cause) {
        super("A versão informada não corresponde à versão atual do setor.", cause);
    }
}
