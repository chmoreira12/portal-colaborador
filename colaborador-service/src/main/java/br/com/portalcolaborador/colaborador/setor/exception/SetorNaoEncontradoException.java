package br.com.portalcolaborador.colaborador.setor.exception;

import java.io.Serial;

public class SetorNaoEncontradoException extends RuntimeException {

    @Serial
    private static final long serialVersionUID = 1L;

    public SetorNaoEncontradoException() {
        super("Setor não encontrado.");
    }
}
