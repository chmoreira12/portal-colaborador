package br.com.portalcolaborador.colaborador.identidade;
/** Acesso exclusivamente de teste ao circuito real, sem alterar política produtiva. */
public final class CircuitoHttpTeste {
    private CircuitoHttpTeste() { }
    public static void reiniciar(ValidadorSessaoInterna consulta){consulta.circuito().reset();}
    public static boolean aberto(ValidadorSessaoInterna consulta){return consulta.circuito().getState()==io.github.resilience4j.circuitbreaker.CircuitBreaker.State.OPEN;}
}
