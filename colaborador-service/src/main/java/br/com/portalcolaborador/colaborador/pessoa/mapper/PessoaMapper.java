package br.com.portalcolaborador.colaborador.pessoa.mapper;

import br.com.portalcolaborador.colaborador.pessoa.dto.*;
import br.com.portalcolaborador.colaborador.pessoa.entity.Pessoa;
import br.com.portalcolaborador.colaborador.setor.entity.Setor;
import org.mapstruct.*;

@Mapper(componentModel = "spring", unmappedTargetPolicy = ReportingPolicy.ERROR)
public interface PessoaMapper {
    @Mapping(target = "nome", source = "request.nome")
    @Mapping(target = "cpf", source = "request.cpf")
    @Mapping(target = "emailCorporativo", source = "request.emailCorporativo")
    @Mapping(target = "matricula", source = "request.matricula")
    @Mapping(target = "cargo", source = "request.cargo")
    @Mapping(target = "dataAdmissao", source = "request.dataAdmissao")
    @Mapping(target = "telefone", source = "request.telefone")
    @Mapping(target = "situacao", source = "request.situacao")
    @Mapping(target = "papel", constant = "COLABORADOR")
    @Mapping(target = "setor", source = "setor")
    Pessoa toEntity(ColaboradorCreateRequest request, Setor setor);

    @Mapping(target = "nome", source = "request.nome")
    @Mapping(target = "cpf", source = "request.cpf")
    @Mapping(target = "emailCorporativo", source = "request.emailCorporativo")
    @Mapping(target = "matricula", source = "request.matricula")
    @Mapping(target = "cargo", source = "request.cargo")
    @Mapping(target = "dataAdmissao", source = "request.dataAdmissao")
    @Mapping(target = "telefone", source = "request.telefone")
    @Mapping(target = "situacao", source = "request.situacao")
    @Mapping(target = "papel", constant = "GERENTE")
    @Mapping(target = "setor", source = "setor")
    Pessoa toEntity(GerenteCreateRequest request, Setor setor);

    @Mapping(target = "setorId", source = "setor.id")
    PessoaResponse toResponse(Pessoa pessoa);
    @Mapping(target = "setorId", source = "setor.id")
    PessoaResumoResponse toResumoResponse(Pessoa pessoa);

    @BeanMapping(ignoreByDefault = true, nullValuePropertyMappingStrategy = NullValuePropertyMappingStrategy.SET_TO_NULL)
    @Mapping(target = "nome", source = "nome")
    @Mapping(target = "cargo", source = "cargo")
    @Mapping(target = "dataAdmissao", source = "dataAdmissao")
    @Mapping(target = "telefone", source = "telefone")
    void update(ColaboradorDadosNaoSensiveisRequest request, @MappingTarget Pessoa pessoa);

    @BeanMapping(ignoreByDefault = true, nullValuePropertyMappingStrategy = NullValuePropertyMappingStrategy.SET_TO_NULL)
    @Mapping(target = "nome", source = "nome")
    @Mapping(target = "cargo", source = "cargo")
    @Mapping(target = "dataAdmissao", source = "dataAdmissao")
    @Mapping(target = "telefone", source = "telefone")
    void update(GerenteDadosNaoSensiveisRequest request, @MappingTarget Pessoa pessoa);

}
