package br.com.portalcolaborador.colaborador.pessoa.repository;

import java.util.Optional;
import java.util.UUID;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import br.com.portalcolaborador.colaborador.pessoa.entity.Pessoa;
import br.com.portalcolaborador.colaborador.pessoa.entity.PapelPessoa;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

public interface PessoaRepository extends JpaRepository<Pessoa, UUID>, JpaSpecificationExecutor<Pessoa> {
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select pessoa from Pessoa pessoa where pessoa.id = :id and pessoa.papel = :papel")
    Optional<Pessoa> findByIdAndPapelForUpdate(@Param("id") UUID id, @Param("papel") PapelPessoa papel);
    boolean existsByCpf(String cpf);
    boolean existsByMatricula(String matricula);
    boolean existsByEmailCorporativo(String emailCorporativo);
    Optional<Pessoa> findByIdAndPapel(UUID id, PapelPessoa papel);
}
