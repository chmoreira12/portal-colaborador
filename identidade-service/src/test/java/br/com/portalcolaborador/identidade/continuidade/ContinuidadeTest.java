package br.com.portalcolaborador.identidade.continuidade;

import java.util.UUID;
import br.com.portalcolaborador.identidade.conta.*;
import io.micrometer.core.instrument.simple.SimpleMeterRegistry;
import org.junit.jupiter.api.Test;
import org.springframework.jdbc.core.JdbcTemplate;
import static org.mockito.Mockito.*;
import static org.assertj.core.api.Assertions.*;

class ContinuidadeTest {
    @Test void shouldLockOrganizationThenPersonBeforeCheckingAndRestricting() {
        var control=mock(ControleAdministrativo.class);var protection=mock(ProtecaoPessoa.class);var eligible=mock(GerentesAptos.class);var jdbc=mock(JdbcTemplate.class);
        var service=new ContinuidadeAdministrativa(control,protection,eligible,jdbc);var person=UUID.randomUUID();var restriction=UUID.randomUUID();
        when(eligible.pessoa(person)).thenReturn(true);when(eligible.quantidade()).thenReturn(2L);
        service.restringirAdministrativamente(person,restriction,TipoRestricao.CADASTRAL,1);
        var order=inOrder(control,protection,eligible);order.verify(control).bloquear();order.verify(protection).bloquear(person);order.verify(eligible).pessoa(person);order.verify(eligible).quantidade();order.verify(protection).restringir(person,restriction,TipoRestricao.CADASTRAL,1);
    }
    @Test void shouldRejectLastEligibleManagerWithoutApplyingRestriction() {
        var control=mock(ControleAdministrativo.class);var protection=mock(ProtecaoPessoa.class);var eligible=mock(GerentesAptos.class);var jdbc=mock(JdbcTemplate.class);
        var person=UUID.randomUUID();when(eligible.pessoa(person)).thenReturn(true);when(eligible.quantidade()).thenReturn(1L);
        assertThatThrownBy(()->new ContinuidadeAdministrativa(control,protection,eligible,jdbc).restringirAdministrativamente(person,UUID.randomUUID(),TipoRestricao.CADASTRAL,1)).isInstanceOf(UltimoGerenteAptoException.class).hasMessage("ULTIMO_GERENTE_APTO");
        verify(protection,never()).restringir(any(),any(),any(),anyLong());verifyNoInteractions(jdbc);
    }
    @Test void shouldNotReportDatabaseFailureAsZeroEligibleManagers() {
        var eligible=mock(GerentesAptos.class);var registry=new SimpleMeterRegistry();
        try {
            when(eligible.quantidade()).thenReturn(2L);new MetricasContinuidade(registry,eligible);
            var gauge=registry.get("identidade.gerentes.aptos").gauge();assertThat(gauge.value()).isEqualTo(2);
            doThrow(new IllegalStateException("INDISPONIVEL")).when(eligible).quantidade();assertThat(gauge.value()).isNaN();
            assertThat(gauge.getId().getTags()).isEmpty();
        } finally {registry.close();}
    }
}
