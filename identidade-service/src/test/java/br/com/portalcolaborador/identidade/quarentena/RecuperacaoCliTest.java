package br.com.portalcolaborador.identidade.quarentena;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.boot.DefaultApplicationArguments;
import org.springframework.core.env.Environment;
import br.com.portalcolaborador.identidade.recuperacao.*;
import static org.assertj.core.api.Assertions.*;
import static org.mockito.Mockito.*;
class RecuperacaoCliTest {
    @Test void shouldRequireExclusiveProfileAndAuditMetadataWithoutTreatingItAsAuthentication() {
        var service=mock(RecuperacaoOperacional.class);var env=mock(Environment.class);var cli=new RecuperacaoCli(service,env);
        var person=UUID.randomUUID();var args=new DefaultApplicationArguments("--alvo=pessoa","--pessoa-id="+person,"--operacao-id="+UUID.randomUUID(),"--responsavel=iam:operador","--motivo=ANALISE_CONCLUIDA");
        when(env.getActiveProfiles()).thenReturn(new String[]{"prod","recuperacao"});
        assertThatThrownBy(()->cli.run(args)).hasMessage("PROFILE_RECUPERACAO_EXCLUSIVO");verifyNoInteractions(service);
        when(env.getActiveProfiles()).thenReturn(new String[]{"recuperacao"});
        when(service.pessoa(eq(person),any())).thenReturn("CONCLUIDA");cli.run(args);assertThat(cli.getExitCode()).isZero();
        doReturn("REJEITADA").when(service).pessoa(eq(person),any());cli.run(args);assertThat(cli.getExitCode()).isEqualTo(2);
        assertThatThrownBy(()->cli.run(new DefaultApplicationArguments("--alvo=pessoa"))).hasMessage("PARAMETROS_RECUPERACAO_INVALIDOS");
    }

    @Test void shouldReplayCompletedPartitionRecoveryBeforeConsultingKafkaOrSuspension() {
        var transaction=mock(TransacaoRecuperacao.class);var audit=mock(AuditoriaRecuperacao.class);
        @SuppressWarnings("unchecked") var consumers=(org.springframework.kafka.core.ConsumerFactory<String,String>)mock(org.springframework.kafka.core.ConsumerFactory.class);
        var store=mock(QuarentenaStore.class);var contract=mock(br.com.portalcolaborador.identidade.provisionamento.ContratoCadastro.class);
        var pedido=new PedidoRecuperacao(UUID.randomUUID(),"iam:operador",PedidoRecuperacao.Motivo.ANALISE_CONCLUIDA);
        when(audit.anterior(pedido,"particoes/"+QuarentenaStore.TOPIC+"/0")).thenReturn("CONCLUIDA");
        assertThat(new RecuperacaoOperacional(transaction,audit,consumers,store,contract,mock(br.com.portalcolaborador.identidade.kafka.MetricasResiliencia.class)).particao(0,pedido)).isEqualTo("CONCLUIDA");
        verifyNoInteractions(transaction,consumers,store,contract);
    }
    @Test void shouldSanitizeMalformedOperationalArgumentsInsteadOfEchoingInput() {
        var service=mock(RecuperacaoOperacional.class);var env=mock(Environment.class);when(env.getActiveProfiles()).thenReturn(new String[]{"recuperacao"});
        var cli=new RecuperacaoCli(service,env);String id=UUID.randomUUID().toString();
        for(var args:java.util.List.of(
            new DefaultApplicationArguments("--alvo=pessoa","--operacao-id=private-token","--responsavel=iam:operador","--motivo=ANALISE_CONCLUIDA"),
            new DefaultApplicationArguments("--alvo=particao","--particao=private-token","--operacao-id="+id,"--responsavel=iam:operador","--motivo=ANALISE_CONCLUIDA"),
            new DefaultApplicationArguments("--alvo=pessoa","--operacao-id="+id,"--responsavel=iam:operador","--motivo=private-token"))) {
            assertThatThrownBy(()->cli.run(args)).hasMessage("PARAMETROS_RECUPERACAO_INVALIDOS").hasNoCause();
        }
        verifyNoInteractions(service);
    }
}
