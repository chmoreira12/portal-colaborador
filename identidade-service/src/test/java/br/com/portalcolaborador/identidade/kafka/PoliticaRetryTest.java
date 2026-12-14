package br.com.portalcolaborador.identidade.kafka;
import java.sql.SQLException;
import org.junit.jupiter.api.Test;
import org.springframework.dao.*;
import org.springframework.util.backoff.BackOffExecution;
import br.com.portalcolaborador.identidade.inbox.IntegridadeEventoException;
import static org.assertj.core.api.Assertions.*;
class PoliticaRetryTest {
    @Test void shouldLimitTransientRetriesAndNeverRecoverUnknownFailures() {
        var safe=ClassificacaoFalhas.classificar(new DataAccessResourceFailureException("private SQL",new SQLException("secret","08006")));
        assertThat(safe.tipo()).isEqualTo(FalhaConsumo.Tipo.TRANSITORIA);assertThat(safe).hasNoCause();
        var backoff=PoliticaRetry.backOff(safe).start();
        assertThat(new long[]{backoff.nextBackOff(),backoff.nextBackOff(),backoff.nextBackOff(),backoff.nextBackOff()})
            .containsExactly(1000,2000,4000,BackOffExecution.STOP);
        var unknown=ClassificacaoFalhas.classificar(new IllegalStateException("secret"));
        assertThat(unknown.tipo()).isEqualTo(FalhaConsumo.Tipo.DESCONHECIDA);
        var indefinite=PoliticaRetry.backOff(unknown).start();for(int i=0;i<20;i++) { assertThat(indefinite.nextBackOff()).isEqualTo(5000); }
    }
    @Test void shouldNotRetryPermanentIntegrityOrLeakSql() {
        for(var e:java.util.List.of(new DataIntegrityViolationException("private"),new IntegridadeEventoException(IntegridadeEventoException.Motivo.INBOX_DIVERGENTE))) {
            var safe=ClassificacaoFalhas.classificar(e);assertThat(safe.tipo()).isEqualTo(FalhaConsumo.Tipo.PERMANENTE);
            assertThat(safe).hasNoCause().hasMessage("KAFKA_CONSUMO_INTERROMPIDO");
            assertThat(PoliticaRetry.backOff(safe).start().nextBackOff()).isEqualTo(BackOffExecution.STOP);
        }
    }
    @Test void shouldInspectOriginalApplicationFailureWhenRollbackAlsoFails() {
        var rollback=new org.springframework.transaction.TransactionSystemException("private rollback",new IllegalStateException("connection closed"));
        rollback.initApplicationException(new DataAccessResourceFailureException("private SQL",new SQLException("private","08006")));
        assertThat(ClassificacaoFalhas.classificar(rollback).tipo()).isEqualTo(FalhaConsumo.Tipo.TRANSITORIA);
        assertThat(ClassificacaoFalhas.classificar(new IllegalStateException("wrapped",new DataIntegrityViolationException("private"))).tipo()).isEqualTo(FalhaConsumo.Tipo.PERMANENTE);
    }
    @org.junit.jupiter.api.Test void shouldTreatInternalInvitationIntegrityFailureAsOperationalWithoutSqlCause() {
        var failure=new br.com.portalcolaborador.identidade.convite.RegistroConviteException();var safe=ClassificacaoFalhas.classificar(failure);
        org.assertj.core.api.Assertions.assertThat(safe.tipo()).isEqualTo(FalhaConsumo.Tipo.DESCONHECIDA);
        org.assertj.core.api.Assertions.assertThat(safe.codigo()).isEqualTo("REGISTRO_CONVITE_INDISPONIVEL");
        org.assertj.core.api.Assertions.assertThat(failure.getCause()).isNull();
    }

}
