package br.com.portalcolaborador.identidade.conta;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import static org.assertj.core.api.Assertions.*;
class ContaTest {
    @Test void shouldKeepActivationSnapshotAndSecurityVersionsIndependent() {
        var account=new Conta(UUID.randomUUID()," PERSON@EMPRESA.EXAMPLE.COM ",Papel.GERENTE,SituacaoCadastral.ATIVO,1);
        assertThat(account.getEmailCorporativo()).isEqualTo("person@empresa.example.com");
        assertThat(account.getEstadoAtivacao()).isEqualTo(EstadoAtivacao.PENDENTE_ATIVACAO);
        assertThat(account.getVersaoObservada()).isEqualTo(1);assertThat(account.getVersaoSegurancaEfetivada()).isZero();
        assertThat(account.elegivelParaIniciarAtivacao(true)).isFalse();assertThat(account.elegivelParaIniciarAtivacao(false)).isTrue();
        assertThat(new Conta(UUID.randomUUID(),"p@empresa.example.com",Papel.COLABORADOR,SituacaoCadastral.INATIVO,1).elegivelParaIniciarAtivacao(false)).isFalse();
        assertThatThrownBy(()->new Conta(UUID.randomUUID(),"p@empresa.example.com",Papel.GERENTE,SituacaoCadastral.ATIVO,0)).isInstanceOf(IllegalArgumentException.class);
    }
}
