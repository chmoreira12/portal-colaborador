package br.com.portalcolaborador.identidade.sessao;

import java.time.Clock;
import org.junit.jupiter.api.*;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import static org.assertj.core.api.Assertions.*;
import static org.mockito.Mockito.*;

class AuditoriaSessoesTest {
    private final JdbcTemplate jdbc=mock(JdbcTemplate.class);
    private final MetricasSessoes metricas=mock(MetricasSessoes.class);
    private final AuditoriaSessoes auditoria=new AuditoriaSessoes(jdbc,Clock.systemUTC(),metricas);
    @BeforeEach void iniciar() {TransactionSynchronizationManager.initSynchronization();}
    @AfterEach void encerrar() {TransactionSynchronizationManager.clearSynchronization();}
    @Test void shouldDeferMetricsUntilCommittedAudit() {
        auditoria.registrar(null,null,null,EventoSessao.AUTENTICACAO,"REJEITADA","AUTENTICACAO_INVALIDA");
        verifyNoInteractions(metricas);
        var callbacks=TransactionSynchronizationManager.getSynchronizations();assertThat(callbacks).hasSize(1);
        callbacks.getFirst().afterCommit();
        verify(metricas).registrar(EventoSessao.AUTENTICACAO,"REJEITADA");
    }
    @Test void shouldNotTurnCommittedSecurityChangeIntoFailureWhenMetricSinkFails() {
        doThrow(new IllegalStateException("FALHA_METRICA_TESTE")).when(metricas).registrar(EventoSessao.REVOGACAO,"CONCLUIDA");
        auditoria.registrar(null,null,null,EventoSessao.REVOGACAO,"CONCLUIDA","LOGOUT");
        var callback=TransactionSynchronizationManager.getSynchronizations().getFirst();
        assertThatCode(callback::afterCommit).doesNotThrowAnyException();
        verify(metricas).registrar(EventoSessao.REVOGACAO,"CONCLUIDA");
    }
}
