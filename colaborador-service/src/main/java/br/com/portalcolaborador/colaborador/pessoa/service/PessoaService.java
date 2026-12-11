package br.com.portalcolaborador.colaborador.pessoa.service;

import java.util.Map;
import java.util.UUID;
import java.util.function.Function;
import java.util.function.Supplier;
import br.com.portalcolaborador.colaborador.pessoa.config.DominiosCorporativos;
import br.com.portalcolaborador.colaborador.pessoa.dto.*;
import br.com.portalcolaborador.colaborador.pessoa.entity.*;
import br.com.portalcolaborador.colaborador.pessoa.exception.*;
import br.com.portalcolaborador.colaborador.pessoa.mapper.PessoaMapper;
import br.com.portalcolaborador.colaborador.pessoa.repository.PessoaRepository;
import br.com.portalcolaborador.colaborador.setor.entity.Setor;
import br.com.portalcolaborador.colaborador.setor.entity.SituacaoSetor;
import br.com.portalcolaborador.colaborador.setor.exception.SetorNaoEncontradoException;
import br.com.portalcolaborador.colaborador.setor.repository.SetorRepository;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import org.hibernate.exception.ConstraintViolationException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.validation.annotation.Validated;

@Service
@Validated
public class PessoaService {
    private static final Logger LOG = LoggerFactory.getLogger(PessoaService.class);
    private static final Map<String, String> CONSTRAINTS = Map.of(
            "uk_pessoas_cpf", "CPF_DUPLICADO", "uk_pessoas_matricula", "MATRICULA_DUPLICADA",
            "uk_pessoas_email_corporativo", "EMAIL_DUPLICADO");
    private final PessoaRepository repository;
    private final SetorRepository setores;
    private final PessoaMapper mapper;
    private final DominiosCorporativos dominios;

    public PessoaService(PessoaRepository repository, SetorRepository setores, PessoaMapper mapper,
            DominiosCorporativos dominios) {
        this.repository = repository;
        this.setores = setores;
        this.mapper = mapper;
        this.dominios = dominios;
    }

    @Transactional
    public PessoaResponse cadastrarColaborador(@NotNull @Valid ColaboradorCreateRequest request) {
        return cadastrar(request.cpf(), request.emailCorporativo(), request.matricula(), request.setorId(),
                setor -> mapper.toEntity(request, setor));
    }

    @Transactional
    public PessoaResponse cadastrarGerente(@NotNull @Valid GerenteCreateRequest request) {
        return cadastrar(request.cpf(), request.emailCorporativo(), request.matricula(), request.setorId(),
                setor -> mapper.toEntity(request, setor));
    }

    private PessoaResponse cadastrar(String cpf, String email, String matricula, UUID setorId,
            Function<Setor, Pessoa> criar) {
        if (!dominios.permite(email)) { throw new DominioCorporativoInvalidoException(); }
        if (repository.existsByCpf(cpf)) { throw new DadosPessoaDuplicadosException("CPF_DUPLICADO"); }
        if (repository.existsByMatricula(matricula)) { throw new DadosPessoaDuplicadosException("MATRICULA_DUPLICADA"); }
        if (repository.existsByEmailCorporativo(email)) { throw new DadosPessoaDuplicadosException("EMAIL_DUPLICADO"); }
        var setor = setorId == null ? null : setorAtivoBloqueado(setorId);
        var pessoa = criar.apply(setor);
        return mapper.toResponse(persistir(() -> repository.saveAndFlush(pessoa)));
    }

    private Setor setorAtivoBloqueado(UUID id) {
        var setor = setores.findByIdForUpdate(id).orElseThrow(SetorNaoEncontradoException::new);
        if (setor.getSituacao() != SituacaoSetor.ATIVO) { throw new SetorInativoException(); }
        return setor;
    }

    private <T> T persistir(Supplier<T> operacao) {
        try {
            return operacao.get();
        } catch (DataIntegrityViolationException exception) {
            for (Throwable cause = exception; cause != null; cause = cause.getCause()) {
                if (cause instanceof ConstraintViolationException violation && "23505".equals(violation.getSQLState())) {
                    var constraint = violation.getConstraintName();
                    var codigo = constraint == null ? null : CONSTRAINTS.get(constraint);
                    if (codigo != null) {
                        LOG.warn("codigo={}", codigo);
                        throw new DadosPessoaDuplicadosException(codigo, exception);
                    }
                }
            }
            LOG.error("codigo=ERRO_PERSISTENCIA_PESSOA");
            throw exception;
        }
    }
}
