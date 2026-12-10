package br.com.portalcolaborador.colaborador.setor.mapper;

import java.time.Instant;
import java.util.UUID;

import br.com.portalcolaborador.colaborador.setor.dto.SetorCreateRequest;
import br.com.portalcolaborador.colaborador.setor.dto.SetorResponse;
import br.com.portalcolaborador.colaborador.setor.dto.SetorResumoResponse;
import br.com.portalcolaborador.colaborador.setor.dto.SetorUpdateRequest;
import br.com.portalcolaborador.colaborador.setor.entity.Setor;
import br.com.portalcolaborador.colaborador.setor.entity.SituacaoSetor;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;
import org.mapstruct.factory.Mappers;
import org.springframework.test.util.ReflectionTestUtils;

import static org.assertj.core.api.Assertions.assertThat;

class SetorMapperTest {

    private final SetorMapper mapper = Mappers.getMapper(SetorMapper.class);

    @Test
    void shouldCreateEntityThroughItsConstructorWithoutPersistenceMetadata() {
        var request = new SetorCreateRequest(" Tecnologia ", " ti ", " Sistemas ", SituacaoSetor.INATIVO);

        var setor = mapper.toEntity(request);

        assertThat(setor.getNome()).isEqualTo("Tecnologia");
        assertThat(setor.getSigla()).isEqualTo("TI");
        assertThat(setor.getDescricao()).isEqualTo("Sistemas");
        assertThat(setor.getSituacao()).isEqualTo(SituacaoSetor.INATIVO);
        assertThat(setor.getId()).isNull();
        assertThat(setor.getCriadoEm()).isNull();
        assertThat(setor.getVersao()).isNull();
    }

    @Test
    void shouldMapCompleteAndSummaryResponses() {
        var setor = existingSetor();

        assertThat(mapper.toResponse(setor)).isEqualTo(new SetorResponse(setor.getId(), "Original", "OR",
                "Descrição anterior", SituacaoSetor.INATIVO, setor.getCriadoEm(), 7L));
        assertThat(mapper.toResumoResponse(setor)).isEqualTo(new SetorResumoResponse(setor.getId(),
                "Original", "OR", SituacaoSetor.INATIVO));
    }

    @Test
    void shouldUpdateOnlyEditableFieldsAndPreserveIdentityVersionSituacaoAndCreation() {
        var setor = existingSetor();
        var original = mapper.toResponse(setor);

        mapper.update(new SetorUpdateRequest(" Novo nome ", " nv-01_ ", " Nova descrição "), setor);

        assertThat(setor.getNome()).isEqualTo("Novo nome");
        assertThat(setor.getSigla()).isEqualTo("NV-01_");
        assertThat(setor.getDescricao()).isEqualTo("Nova descrição");
        assertThat(setor.getId()).isEqualTo(original.id());
        assertThat(setor.getVersao()).isEqualTo(original.versao());
        assertThat(setor.getSituacao()).isEqualTo(original.situacao());
        assertThat(setor.getCriadoEm()).isEqualTo(original.criadoEm());
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {" ", "\t"})
    void shouldClearPreviousDescriptionOnPutAndReturnNullInResponse(String descricao) {
        var setor = existingSetor();

        mapper.update(new SetorUpdateRequest("Nome", "TI", descricao), setor);

        assertThat(setor.getDescricao()).isNull();
        assertThat(mapper.toResponse(setor).descricao()).isNull();
    }

    private Setor existingSetor() {
        var setor = new Setor("Original", "OR", "Descrição anterior", SituacaoSetor.INATIVO);
        // Somente fixture unitária: não simula nem comprova persistência.
        ReflectionTestUtils.setField(setor, "id", UUID.fromString("76b986de-826f-4290-a7f2-4b9d6718e530"));
        ReflectionTestUtils.setField(setor, "criadoEm", Instant.parse("2026-12-10T10:15:30Z"));
        ReflectionTestUtils.setField(setor, "versao", 7L);
        return setor;
    }
}
