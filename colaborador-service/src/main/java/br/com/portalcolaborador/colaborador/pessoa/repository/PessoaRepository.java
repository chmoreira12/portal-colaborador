package br.com.portalcolaborador.colaborador.pessoa.repository;

import java.util.Optional;
import java.util.UUID;
import br.com.portalcolaborador.colaborador.pessoa.entity.Pessoa;
import br.com.portalcolaborador.colaborador.pessoa.entity.PapelPessoa;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

public interface PessoaRepository extends JpaRepository<Pessoa, UUID>, JpaSpecificationExecutor<Pessoa> {
    boolean existsByCpf(String cpf);
    boolean existsByMatricula(String matricula);
    boolean existsByEmailCorporativo(String emailCorporativo);
    Optional<Pessoa> findByIdAndPapel(UUID id, PapelPessoa papel);
}
