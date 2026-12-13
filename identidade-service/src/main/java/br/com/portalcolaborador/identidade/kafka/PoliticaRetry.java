package br.com.portalcolaborador.identidade.kafka;

import org.springframework.kafka.listener.*;
import org.springframework.kafka.support.ExponentialBackOffWithMaxRetries;
import org.springframework.util.backoff.*;

/** Policy pronta para composição com recuperação durável; nunca usa o recoverer padrão que descarta. */
public final class PoliticaRetry {
    private PoliticaRetry() { }
    public static BackOff backOff(Throwable failure) {
        return switch(ClassificacaoFalhas.classificar(failure).tipo()) {
            case PERMANENTE, SUSPENSA -> new FixedBackOff(0,0);
            case DESCONHECIDA -> new FixedBackOff(5000,FixedBackOff.UNLIMITED_ATTEMPTS);
            case TRANSITORIA -> {
                var backoff=new ExponentialBackOffWithMaxRetries(3);
                backoff.setInitialInterval(1000);backoff.setMultiplier(2);backoff.setMaxInterval(5000);yield backoff;
            }
        };
    }
    public static DefaultErrorHandler criar(ConsumerRecordRecoverer recoverer) {
        var handler=new DefaultErrorHandler(recoverer,new FixedBackOff(5000,FixedBackOff.UNLIMITED_ATTEMPTS));
        handler.setBackOffFunction((record,failure)->backOff(failure));
        handler.setResetStateOnRecoveryFailure(false);
        return handler;
    }
}
