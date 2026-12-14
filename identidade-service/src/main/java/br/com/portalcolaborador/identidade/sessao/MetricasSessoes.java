package br.com.portalcolaborador.identidade.sessao;
import io.micrometer.core.instrument.MeterRegistry;
import org.springframework.stereotype.Component;
@Component
public class MetricasSessoes {
    private final MeterRegistry registry;
    public MetricasSessoes(MeterRegistry registry) {this.registry=registry;}
    public void registrar(EventoSessao evento,String resultado) {
        switch(evento) {
            case AUTENTICACAO -> registry.counter("portal.autenticacao.resultados","resultado",resultado).increment();
            case CRIACAO -> registry.counter("portal.sessoes.criadas").increment();
            case RENOVACAO -> registry.counter("portal.sessoes.renovacoes","resultado",resultado).increment();
            case REUTILIZACAO -> registry.counter("portal.sessoes.reutilizacoes").increment();
            case REVOGACAO -> registry.counter("portal.sessoes.revogacoes","resultado",resultado).increment();
            case REVOGACAO_GLOBAL -> registry.counter("portal.sessoes.revogacoes.globais","resultado",resultado).increment();
            case CRIPTOGRAFIA -> registry.counter("portal.autenticacao.falhas.criptograficas").increment();
        }
    }
}
