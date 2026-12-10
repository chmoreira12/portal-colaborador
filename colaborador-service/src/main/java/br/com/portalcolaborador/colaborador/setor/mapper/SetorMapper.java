package br.com.portalcolaborador.colaborador.setor.mapper;

import br.com.portalcolaborador.colaborador.setor.dto.SetorCreateRequest;
import br.com.portalcolaborador.colaborador.setor.dto.SetorResumoResponse;
import br.com.portalcolaborador.colaborador.setor.dto.SetorResponse;
import br.com.portalcolaborador.colaborador.setor.dto.SetorUpdateRequest;
import br.com.portalcolaborador.colaborador.setor.entity.Setor;
import org.mapstruct.BeanMapping;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.MappingTarget;
import org.mapstruct.NullValuePropertyMappingStrategy;
import org.mapstruct.ReportingPolicy;

@Mapper(componentModel = "spring", unmappedTargetPolicy = ReportingPolicy.ERROR)
public interface SetorMapper {

    Setor toEntity(SetorCreateRequest request);

    SetorResponse toResponse(Setor setor);

    SetorResumoResponse toResumoResponse(Setor setor);

    @BeanMapping(ignoreByDefault = true,
            nullValuePropertyMappingStrategy = NullValuePropertyMappingStrategy.SET_TO_NULL)
    @Mapping(target = "nome", source = "nome")
    @Mapping(target = "sigla", source = "sigla")
    @Mapping(target = "descricao", source = "descricao")
    void update(SetorUpdateRequest request, @MappingTarget Setor setor);
}
