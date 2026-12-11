package br.com.portalcolaborador.colaborador.setor.service;

import java.util.UUID;

import br.com.portalcolaborador.colaborador.common.dto.PageResponse;
import br.com.portalcolaborador.colaborador.setor.dto.SetorCreateRequest;
import br.com.portalcolaborador.colaborador.setor.dto.SetorFiltro;
import br.com.portalcolaborador.colaborador.setor.dto.SetorResponse;
import br.com.portalcolaborador.colaborador.setor.dto.SetorResumoResponse;
import br.com.portalcolaborador.colaborador.setor.entity.Setor;
import br.com.portalcolaborador.colaborador.setor.exception.SiglaDuplicadaException;
import br.com.portalcolaborador.colaborador.setor.exception.SetorNaoEncontradoException;
import br.com.portalcolaborador.colaborador.setor.mapper.SetorMapper;
import br.com.portalcolaborador.colaborador.setor.repository.SetorRepository;
import br.com.portalcolaborador.colaborador.setor.specification.SetorSpecification;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import org.hibernate.exception.ConstraintViolationException;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.validation.annotation.Validated;

@Service
@Validated
public class SetorService {

    private final SetorRepository setorRepository;
    private final SetorMapper setorMapper;

    public SetorService(SetorRepository setorRepository, SetorMapper setorMapper) {
        this.setorRepository = setorRepository;
        this.setorMapper = setorMapper;
    }

    @Transactional
    public SetorResponse cadastrar(@NotNull @Valid SetorCreateRequest request) {
        if (setorRepository.existsBySigla(request.sigla())) {
            throw new SiglaDuplicadaException();
        }

        var setor = setorMapper.toEntity(request);
        Setor persistido;
        try {
            persistido = setorRepository.saveAndFlush(setor);
        } catch (DataIntegrityViolationException exception) {
            for (Throwable cause = exception; cause != null; cause = cause.getCause()) {
                if (cause instanceof ConstraintViolationException violation
                        && "uk_setores_sigla".equals(violation.getConstraintName())
                        && "23505".equals(violation.getSQLState())) {
                    throw new SiglaDuplicadaException(exception);
                }
            }
            throw exception;
        }
        return setorMapper.toResponse(persistido);
    }

    @Transactional(readOnly = true)
    public SetorResponse buscarPorId(@NotNull UUID id) {
        return setorRepository.findById(id).map(setorMapper::toResponse)
                .orElseThrow(SetorNaoEncontradoException::new);
    }

    @Transactional(readOnly = true)
    public PageResponse<SetorResumoResponse> listar(@NotNull @Valid SetorFiltro filtro, @NotNull Pageable pageable) {
        var paginacao = SetorPaginacao.validar(pageable);
        var page = setorRepository.findAll(SetorSpecification.comFiltro(filtro), paginacao);
        var items = page.getContent().stream().map(setorMapper::toResumoResponse).toList();
        return new PageResponse<>(items, page.getNumber(), page.getSize(), page.getTotalElements(), page.getTotalPages());
    }
}
