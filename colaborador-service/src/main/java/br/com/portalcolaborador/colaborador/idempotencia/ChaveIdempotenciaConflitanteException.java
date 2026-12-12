package br.com.portalcolaborador.colaborador.idempotencia;
public class ChaveIdempotenciaConflitanteException extends RuntimeException {
    @java.io.Serial private static final long serialVersionUID = 1L;
    public ChaveIdempotenciaConflitanteException() { super("A chave já foi utilizada com outra entrada neste escopo."); }
}
