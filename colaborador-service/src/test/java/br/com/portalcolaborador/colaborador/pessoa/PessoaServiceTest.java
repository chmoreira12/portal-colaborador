package br.com.portalcolaborador.colaborador.pessoa;

import java.sql.SQLException;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import br.com.portalcolaborador.colaborador.pessoa.config.DominiosCorporativos;
import br.com.portalcolaborador.colaborador.pessoa.dto.*;
import br.com.portalcolaborador.colaborador.pessoa.exception.*;
import br.com.portalcolaborador.colaborador.pessoa.mapper.PessoaMapper;
import br.com.portalcolaborador.colaborador.pessoa.repository.PessoaRepository;
import br.com.portalcolaborador.colaborador.pessoa.service.PessoaService;
import br.com.portalcolaborador.colaborador.setor.entity.*;
import br.com.portalcolaborador.colaborador.setor.repository.SetorRepository;
import org.hibernate.exception.ConstraintViolationException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.mapstruct.factory.Mappers;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.dao.DataIntegrityViolationException;
import static org.assertj.core.api.Assertions.*;
import static org.mockito.Mockito.*;
import static org.mockito.ArgumentMatchers.any;

@ExtendWith(MockitoExtension.class)
class PessoaServiceTest {
    @Mock private PessoaRepository repository;
    @Mock private SetorRepository setores;
    private PessoaService service;
    private final DominiosCorporativos domains = new DominiosCorporativos();
    private final GerenteCreateRequest request = new GerenteCreateRequest(" Nome ", "529.982.247-25",
            " A@EMPRESA.EXAMPLE.COM ", " 001-g ", "Cargo", null, LocalDate.of(2027, 1, 15), null,
            br.com.portalcolaborador.colaborador.pessoa.entity.SituacaoPessoa.ATIVO);
    @BeforeEach
    void setup() {
        domains.setDominiosPermitidos(List.of("empresa.example.com"));
        service = new PessoaService(repository, setores, Mappers.getMapper(PessoaMapper.class), domains,mock(br.com.portalcolaborador.colaborador.bootstrap.ControleBootstrap.class));
    }
    @Test
    void shouldCheckNormalizedGlobalKeysBeforeSavingAndUseServerRole() {
        when(repository.saveAndFlush(any())).thenAnswer(call -> call.getArgument(0));
        var response = service.cadastrarGerente(request);
        assertThat(response.papel()).isEqualTo(br.com.portalcolaborador.colaborador.pessoa.entity.PapelPessoa.GERENTE);
        verify(repository).existsByCpf("52998224725");
        verify(repository).existsByMatricula("001-G");
        verify(repository).existsByEmailCorporativo("a@empresa.example.com");
        verifyNoInteractions(setores);
    }
    @Test
    void shouldRejectAbsentCorporateConfigurationBeforePersistence() {
        domains.setDominiosPermitidos(List.of());
        assertThatThrownBy(() -> service.cadastrarGerente(request)).isInstanceOf(DominioCorporativoInvalidoException.class);
        verifyNoInteractions(repository, setores);
    }
    @Test
    void shouldRejectDuplicateWithoutSaving() {
        when(repository.existsByCpf(request.cpf())).thenReturn(true);
        assertThatThrownBy(() -> service.cadastrarGerente(request)).isInstanceOf(DadosPessoaDuplicadosException.class);
        verify(repository, never()).saveAndFlush(any());
    }
    @ParameterizedTest
    @CsvSource({"uk_pessoas_cpf,CPF_DUPLICADO", "uk_pessoas_matricula,MATRICULA_DUPLICADA", "uk_pessoas_email_corporativo,EMAIL_DUPLICADO"})
    void shouldTranslateOnlyKnownConcurrentConstraint(String constraint, String code) {
        var violation = new ConstraintViolationException("interno", new SQLException("interno", "23505"), constraint);
        when(repository.saveAndFlush(any())).thenThrow(new DataIntegrityViolationException("interno", violation));
        assertThatThrownBy(() -> service.cadastrarGerente(request)).isInstanceOf(DadosPessoaDuplicadosException.class)
                .satisfies(error -> assertThat(((DadosPessoaDuplicadosException) error).getCodigo()).isEqualTo(code));
    }
    @ParameterizedTest
    @CsvSource({"outra,23505", "uk_pessoas_cpf,23514"})
    void shouldPropagateUnrelatedConstraintOrState(String constraint, String state) {
        var failure = new DataIntegrityViolationException("interno", new ConstraintViolationException("interno",
                new SQLException("interno", state), constraint));
        when(repository.saveAndFlush(any())).thenThrow(failure);
        assertThatThrownBy(() -> service.cadastrarGerente(request)).isSameAs(failure);
    }
    @Test
    void shouldReturnMappedDetailUsingOnlyTheRequestedRole() {
        var id = UUID.randomUUID();
        var person = new br.com.portalcolaborador.colaborador.pessoa.entity.Pessoa(request.nome(), request.cpf(),
                request.emailCorporativo(), request.matricula(), request.cargo(), null, request.dataAdmissao(), null,
                request.situacao(), br.com.portalcolaborador.colaborador.pessoa.entity.PapelPessoa.GERENTE);
        org.springframework.test.util.ReflectionTestUtils.setField(person, "id", id);
        when(repository.findByIdAndPapel(id, person.getPapel())).thenReturn(Optional.of(person));
        var response = service.buscarGerentePorId(id);
        assertThat(response.id()).isEqualTo(id);
        assertThat(response.cpf()).isEqualTo(request.cpf());
        assertThat(response.papel()).isEqualTo(person.getPapel());
        verify(repository).findByIdAndPapel(id, person.getPapel());
        verifyNoMoreInteractions(repository);
        verifyNoInteractions(setores);
    }

    @Test
    void shouldAcquireDestinationWriteLockAndRejectInactiveSector() {
        var id = UUID.randomUUID();
        when(setores.findByIdForUpdate(id)).thenReturn(Optional.of(new Setor("Setor", "TEST", null, SituacaoSetor.INATIVO)));
        var linked = new GerenteCreateRequest(request.nome(), request.cpf(), request.emailCorporativo(), request.matricula(),
                request.cargo(), id, request.dataAdmissao(), null, request.situacao());
        assertThatThrownBy(() -> service.cadastrarGerente(linked)).isInstanceOf(SetorInativoException.class);
        verify(repository, never()).saveAndFlush(any());
    }
}
