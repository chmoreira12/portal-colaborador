package br.com.portalcolaborador.colaborador.bootstrap;

import java.util.*;
import org.junit.jupiter.api.Test;
import jakarta.validation.Validator;
import br.com.portalcolaborador.colaborador.idempotencia.EntradaCanonica;
import br.com.portalcolaborador.colaborador.pessoa.dto.GerenteCreateRequest;
import br.com.portalcolaborador.colaborador.pessoa.entity.SituacaoPessoa;
import br.com.portalcolaborador.colaborador.outbox.EmailIncompativelException;
import static org.mockito.Mockito.*;
import static org.assertj.core.api.Assertions.*;

class ServicoBootstrapTest {
    @Test void shouldClassifySchemaEmailRejectionAsInvalidConfigurationAndAuditWithoutCause() {
        var validator=mock(Validator.class);var canonical=mock(EntradaCanonica.class);var transaction=mock(TransacaoBootstrap.class);var audit=mock(AuditoriaBootstrap.class);
        var dto=new GerenteCreateRequest("Sintético","52998224725","boot@empresa.example","BOOT","Gerente",null,java.time.LocalDate.of(2026,1,1),null,SituacaoPessoa.ATIVO);
        var request=new PedidoBootstrap(UUID.randomUUID(),"operador:teste",dto,java.security.SecureRandom.getSeed(32),"v1");
        when(validator.validate(dto)).thenReturn(Set.of());when(canonical.bytes(dto,null)).thenReturn(new byte[0]);
        when(transaction.executar(eq(request),any())).thenThrow(new EmailIncompativelException());
        assertThatThrownBy(()->new ServicoBootstrap(validator,canonical,transaction,audit).executar(request)).isInstanceOf(BootstrapRejeitadoException.class).hasMessage("CONFIGURACAO_INVALIDA").hasNoCause();
        verify(audit).rejeicao(request,BootstrapRejeitadoException.Codigo.CONFIGURACAO_INVALIDA);
    }
}
