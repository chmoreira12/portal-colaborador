package br.com.portalcolaborador.colaborador.setor.exception;

import java.io.Serial;

public class SiglaDuplicadaException extends RuntimeException {

    @Serial
    private static final long serialVersionUID = 1L;

    public SiglaDuplicadaException() {
        this(null);
    }

    public SiglaDuplicadaException(Throwable cause) {
        super("Já existe um setor com a sigla informada.", cause);
    }
}
