package br.com.portalcolaborador.colaborador.pessoa;
import java.time.LocalDate;
import java.util.Optional;
import java.util.UUID;
import br.com.portalcolaborador.colaborador.pessoa.config.DominiosCorporativos;
import br.com.portalcolaborador.colaborador.pessoa.dto.*;
import br.com.portalcolaborador.colaborador.pessoa.entity.*;
import br.com.portalcolaborador.colaborador.pessoa.exception.*;
import br.com.portalcolaborador.colaborador.pessoa.mapper.PessoaMapper;
import br.com.portalcolaborador.colaborador.pessoa.repository.PessoaRepository;
import br.com.portalcolaborador.colaborador.pessoa.service.PessoaService;
import br.com.portalcolaborador.colaborador.setor.entity.*;
import br.com.portalcolaborador.colaborador.setor.repository.SetorRepository;
import org.junit.jupiter.api.Test;
import org.mapstruct.factory.Mappers;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.orm.ObjectOptimisticLockingFailureException;
import static org.assertj.core.api.Assertions.*;
import static org.mockito.Mockito.*;

class PessoaAtualizacaoTest {
    @Test
    void shouldCompareVersionBeforeMutationAndKeepNoopAssociationWithoutSectorLookup() {
        var repo = mock(PessoaRepository.class);
        var setores = mock(SetorRepository.class);
        var service = new PessoaService(repo, setores, Mappers.getMapper(PessoaMapper.class), new DominiosCorporativos(),mock(br.com.portalcolaborador.colaborador.bootstrap.ControleBootstrap.class));
        var id = UUID.randomUUID();
        var setorId = UUID.randomUUID();
        var setor = new Setor("Histórico", "HIST", null, SituacaoSetor.INATIVO);
        ReflectionTestUtils.setField(setor, "id", setorId);
        var person = new Pessoa("Nome", "52998224725", "a@empresa.example.com", "001", "Cargo", setor,
                LocalDate.of(2026, 1, 1), null, SituacaoPessoa.ATIVO, PapelPessoa.GERENTE);
        ReflectionTestUtils.setField(person, "versao", 4L);
        when(repo.findByIdAndPapelForUpdate(id, PapelPessoa.GERENTE)).thenReturn(Optional.of(person));
        var request = new GerenteDadosNaoSensiveisRequest("Nome", "Cargo", setorId, person.getDataAdmissao(), null);
        assertThatThrownBy(() -> service.atualizarGerente(id, 3L, request)).isInstanceOf(VersaoPessoaDesatualizadaException.class);
        verify(repo, never()).flush();
        service.atualizarGerente(id, 4L, request);
        verify(repo).flush();
        verify(repo, never()).save(any());
        verifyNoInteractions(setores);
        assertThat(person.getSetor()).isSameAs(setor);
    }
    @Test
    void shouldLockPersonBeforeNewDestinationAndTranslateOnlyOptimisticConflict() {
        var repo = mock(PessoaRepository.class);
        var setores = mock(SetorRepository.class);
        var service = new PessoaService(repo, setores, Mappers.getMapper(PessoaMapper.class), new DominiosCorporativos(),mock(br.com.portalcolaborador.colaborador.bootstrap.ControleBootstrap.class));
        var id = UUID.randomUUID();
        var destinoId = UUID.randomUUID();
        var destino = new Setor("Destino", "DST", null, SituacaoSetor.ATIVO);
        var person = new Pessoa("Nome", "52998224725", "a@empresa.example.com", "001", "Cargo", null,
                LocalDate.of(2026, 1, 1), null, SituacaoPessoa.ATIVO, PapelPessoa.GERENTE);
        ReflectionTestUtils.setField(person, "versao", 0L);
        when(repo.findByIdAndPapelForUpdate(id, PapelPessoa.GERENTE)).thenReturn(Optional.of(person));
        when(setores.findByIdForUpdate(destinoId)).thenReturn(Optional.of(destino));
        doThrow(new ObjectOptimisticLockingFailureException(Pessoa.class, id)).when(repo).flush();
        assertThatThrownBy(() -> service.atualizarGerente(id, 0L,
                new GerenteDadosNaoSensiveisRequest("Novo", "Cargo", destinoId, person.getDataAdmissao(), null)))
                .isInstanceOf(VersaoPessoaDesatualizadaException.class);
        var order = inOrder(repo, setores);
        order.verify(repo).findByIdAndPapelForUpdate(id, PapelPessoa.GERENTE);
        order.verify(setores).findByIdForUpdate(destinoId);
        order.verify(repo).flush();
    }
}
