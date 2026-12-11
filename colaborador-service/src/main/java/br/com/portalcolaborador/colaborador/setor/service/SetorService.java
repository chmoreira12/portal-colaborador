package br.com.portalcolaborador.colaborador.setor.service;

import java.util.UUID;
import java.util.function.Supplier;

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
import br.com.portalcolaborador.colaborador.setor.dto.SetorUpdateRequest;
import br.com.portalcolaborador.colaborador.setor.dto.SituacaoRequest;
import br.com.portalcolaborador.colaborador.setor.exception.VersaoDesatualizadaException;
import jakarta.validation.Valid;
import jakarta.validation.constraints.PositiveOrZero;
import org.springframework.dao.OptimisticLockingFailureException;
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
        var persistido = persistir(() -> setorRepository.saveAndFlush(setor));
        return setorMapper.toResponse(persistido);
    }

    @Transactional
    public SetorResponse atualizar(@NotNull UUID id, @NotNull @PositiveOrZero Long versaoEsperada,
            @NotNull @Valid SetorUpdateRequest request) {
        var setor = buscarParaAlteracao(id, versaoEsperada);
        if (setorRepository.existsBySiglaAndIdNot(request.sigla(), id)) {
            throw new SiglaDuplicadaException();
        }
        setorMapper.update(request, setor);
        flush();
        return setorMapper.toResponse(setor);
    }

    @Transactional
    public SetorResponse alterarSituacao(@NotNull UUID id, @NotNull @PositiveOrZero Long versaoEsperada,
            @NotNull @Valid SituacaoRequest request) {
        var setor = buscarParaAlteracao(id, versaoEsperada);
        if (setor.getSituacao() != request.situacao()) {
            setor.setSituacao(request.situacao());
            flush();
        }
        return setorMapper.toResponse(setor);
    }

    private Setor buscarParaAlteracao(UUID id, Long versaoEsperada) {
        var setor = setorRepository.findByIdForUpdate(id).orElseThrow(SetorNaoEncontradoException::new);
        if (!versaoEsperada.equals(setor.getVersao())) {
            throw new VersaoDesatualizadaException();
        }
        return setor;
    }

    private void flush() {
        persistir(() -> {
            setorRepository.flush();
            return null;
        });
    }

    private <T> T persistir(Supplier<T> operacao) {
        try {
            return operacao.get();
        } catch (DataIntegrityViolationException exception) {
            for (Throwable cause = exception; cause != null; cause = cause.getCause()) {
                if (cause instanceof ConstraintViolationException violation
                        && "uk_setores_sigla".equals(violation.getConstraintName())
                        && "23505".equals(violation.getSQLState())) {
                    throw new SiglaDuplicadaException(exception);
                }
            }
            throw exception;
        } catch (OptimisticLockingFailureException exception) {
            throw new VersaoDesatualizadaException(exception);
        }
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
