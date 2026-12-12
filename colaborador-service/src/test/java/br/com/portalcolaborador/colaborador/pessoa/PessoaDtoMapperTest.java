package br.com.portalcolaborador.colaborador.pessoa;
import java.time.LocalDate;
import java.util.UUID;
import br.com.portalcolaborador.colaborador.pessoa.dto.*;
import br.com.portalcolaborador.colaborador.pessoa.entity.*;
import br.com.portalcolaborador.colaborador.pessoa.mapper.PessoaMapper;
import br.com.portalcolaborador.colaborador.setor.entity.*;
import org.junit.jupiter.api.Test;
import org.mapstruct.factory.Mappers;
import jakarta.validation.Validation;
import static org.assertj.core.api.Assertions.*;

class PessoaDtoMapperTest {
    private final PessoaMapper mapper = Mappers.getMapper(PessoaMapper.class);
    private final LocalDate date = LocalDate.of(2027, 1, 15);

    @Test
    void shouldValidateNormalizedInputAndDifferentSectorRequirementsWithoutInventingDateLimit() {
        try (var factory = Validation.buildDefaultValidatorFactory()) {
            var validator = factory.getValidator();
            var manager = new GerenteCreateRequest(" João ", "529.982.247-25", " A@EMPRESA.EXAMPLE.COM ",
                    " 001-a ", " Cargo ", null, date, "11987654321", SituacaoPessoa.ATIVO);
            assertThat(validator.validate(manager)).isEmpty();
            assertThat(manager.cpf()).isEqualTo("52998224725");
            assertThat(manager.telefone()).isEqualTo("+5511987654321");
            assertThat(manager.matricula()).isEqualTo("001-A");
            assertThat(validator.validate(new ColaboradorCreateRequest(manager.nome(), manager.cpf(),
                    manager.emailCorporativo(), manager.matricula(), manager.cargo(), null, date, null,
                    SituacaoPessoa.ATIVO))).extracting(v -> v.getPropertyPath().toString()).contains("setorId");
            var invalid = new GerenteCreateRequest("N".repeat(151), "529..982247-25", "x".repeat(255),
                    "M".repeat(41), "C".repeat(101), null, null, "123", null);
            assertThat(validator.validate(invalid)).extracting(v -> v.getPropertyPath().toString())
                    .contains("nome", "cpf", "emailCorporativo", "matricula", "cargo", "dataAdmissao", "telefone", "situacao");
            var limits = new GerenteCreateRequest("N".repeat(150), "52998224725",
                    "a@empresa.example.com", "0".repeat(40), "C".repeat(100), null, date, " ", SituacaoPessoa.INATIVO);
            assertThat(validator.validate(limits)).isEmpty();
            assertThat(limits.telefone()).isNull();
        }
    }

    @Test
    void shouldMapBothServerDefinedRolesAndResolveOnlyProvidedAssociation() {
        var setor = new Setor("Setor", "DTO", null, SituacaoSetor.ATIVO);
        var setorId = UUID.randomUUID();
        org.springframework.test.util.ReflectionTestUtils.setField(setor, "id", setorId);
        var request = new ColaboradorCreateRequest("Nome", "52998224725", "a@empresa.example.com",
                "001", "Cargo", setorId, date, null, SituacaoPessoa.ATIVO);
        var employee = mapper.toEntity(request, setor);
        assertThat(employee.getPapel()).isEqualTo(PapelPessoa.COLABORADOR);
        assertThat(employee.getSetor()).isSameAs(setor);
        assertThat(employee.getVersaoIntegracao()).isEqualTo(1L);
        var manager = mapper.toEntity(new GerenteCreateRequest(request.nome(), request.cpf(),
                request.emailCorporativo(), request.matricula(), request.cargo(), null, date, null, request.situacao()), null);
        assertThat(manager.getPapel()).isEqualTo(PapelPessoa.GERENTE);
        assertThat(manager.getSetor()).isNull();
        var full = mapper.toResponse(employee);
        assertThat(full.cpf()).isEqualTo(request.cpf());
        assertThat(full.setorId()).isEqualTo(setorId);
        var summary = mapper.toResumoResponse(employee);
        assertThat(summary.setorId()).isEqualTo(setorId);
        assertThat(java.util.Arrays.stream(PessoaResumoResponse.class.getRecordComponents()).map(c -> c.getName()))
                .doesNotContain("cpf", "telefone", "versaoIntegracao", "setor");
        assertThat(java.util.Arrays.stream(PessoaResponse.class.getRecordComponents()).map(c -> c.getName()))
                .doesNotContain("versaoIntegracao", "senha", "setor");
    }

    @Test
    void shouldUpdateOnlyAllowedFieldsAndRemoveOptionalPhoneWithoutResolvingSector() {
        var person = new Pessoa("Antes", "52998224725", "a@empresa.example.com", "001", "Cargo", null,
                date, "+5511987654321", SituacaoPessoa.INATIVO, PapelPessoa.GERENTE);
        var id = UUID.randomUUID();
        var created = java.time.Instant.parse("2026-01-01T00:00:00Z");
        org.springframework.test.util.ReflectionTestUtils.setField(person, "id", id);
        org.springframework.test.util.ReflectionTestUtils.setField(person, "criadoEm", created);
        org.springframework.test.util.ReflectionTestUtils.setField(person, "versao", 4L);
        mapper.update(new GerenteDadosNaoSensiveisRequest("Depois", "Novo cargo", UUID.randomUUID(), date, null), person);
        assertThat(person.getNome()).isEqualTo("Depois");
        assertThat(person.getCargo()).isEqualTo("Novo cargo");
        assertThat(person.getTelefone()).isNull();
        assertThat(person.getSetor()).isNull();
        assertThat(person.getId()).isEqualTo(id);
        assertThat(person.getCriadoEm()).isEqualTo(created);
        assertThat(person.getVersao()).isEqualTo(4L);
        assertThat(person.getVersaoIntegracao()).isEqualTo(1L);
        assertThat(person.getCpf()).isEqualTo("52998224725");
        assertThat(person.getMatricula()).isEqualTo("001");
        assertThat(person.getEmailCorporativo()).isEqualTo("a@empresa.example.com");
        assertThat(person.getPapel()).isEqualTo(PapelPessoa.GERENTE);
        assertThat(person.getSituacao()).isEqualTo(SituacaoPessoa.INATIVO);
        mapper.update(new ColaboradorDadosNaoSensiveisRequest("Três", "Cargo", UUID.randomUUID(), date, null), person);
        assertThat(person.getNome()).isEqualTo("Três");
        assertThat(person.getPapel()).isEqualTo(PapelPessoa.GERENTE);
    }
}
