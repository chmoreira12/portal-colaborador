package br.com.portalcolaborador.colaborador.idempotencia;
import java.time.LocalDate;
import java.util.UUID;
import br.com.portalcolaborador.colaborador.pessoa.dto.*;
import br.com.portalcolaborador.colaborador.pessoa.entity.*;
import br.com.portalcolaborador.colaborador.setor.dto.SetorCreateRequest;
import br.com.portalcolaborador.colaborador.setor.entity.SituacaoSetor;
import org.junit.jupiter.api.Test;
import tools.jackson.databind.json.JsonMapper;
import static org.assertj.core.api.Assertions.*;
class EntradaCanonicaTest {
    private final EntradaCanonica canonical = new EntradaCanonica(JsonMapper.builder().build());
    @Test
    void shouldHashNormalizedEquivalentInputAndIncludeExpectedVersionWithoutAmbiguousConcatenation() {
        var first = new SetorCreateRequest(" Nome ", " ti ", " ", SituacaoSetor.ATIVO);
        var equivalent = new SetorCreateRequest("Nome", "TI", null, SituacaoSetor.ATIVO);
        assertThat(canonical.hash(first, null)).matches("[0-9a-f]{64}").isEqualTo(canonical.hash(equivalent, null));
        assertThat(canonical.hash(first, 0L)).isNotEqualTo(canonical.hash(first, 1L)).isNotEqualTo(canonical.hash(first, null));
        assertThat(canonical.hash(new SetorCreateRequest("AB", "C", null, SituacaoSetor.ATIVO), null))
                .isNotEqualTo(canonical.hash(new SetorCreateRequest("A", "BC", null, SituacaoSetor.ATIVO), null));
        var p = new GerenteCreateRequest(" Nome ", "529.982.247-25", " A@EMPRESA.EXAMPLE.COM ", " 001 ",
                " Cargo ", null, LocalDate.of(2026,1,15), "11987654321", SituacaoPessoa.ATIVO);
        var same = new GerenteCreateRequest("Nome", "52998224725", "a@empresa.example.com", "001", "Cargo",
                null, p.dataAdmissao(), "+5511987654321", p.situacao());
        assertThat(canonical.hash(p, null)).isEqualTo(canonical.hash(same, null));
        assertThatThrownBy(() -> canonical.hash(java.util.Map.of("token", "ficticio"), null)).isInstanceOf(IllegalArgumentException.class);
    }
    @Test
    void shouldNormalizeEquivalentEditRoutesByResolvedPersonIdAndKeepActorAndResourceSeparate() {
        var context = new ContextoComando(UUID.randomUUID(), UUID.randomUUID());
        var person = UUID.randomUUID();
        assertThat(IdentidadeComando.atualizarPessoa(context, person)).isEqualTo(IdentidadeComando.atualizarPessoa(context, person));
        assertThat(IdentidadeComando.atualizarPessoa(context, person)).isNotEqualTo(IdentidadeComando.atualizarPessoa(context, UUID.randomUUID()));
        assertThatThrownBy(() -> new IdentidadeComando(context, "POST", "pessoas/me?token=ficticio")).isInstanceOf(IllegalArgumentException.class);
        assertThat(new IdempotenciaProperties().getRetencao()).isEqualTo(java.time.Duration.ofDays(7));
        var date = LocalDate.of(2026, 1, 15);
        var employee = new ColaboradorDadosNaoSensiveisRequest("Nome", "Cargo", person, date, null);
        var manager = new GerenteDadosNaoSensiveisRequest("Nome", "Cargo", person, date, null);
        assertThat(canonical.hash(employee, 0L)).isNotEqualTo(canonical.hash(manager, 0L));
    }
}
