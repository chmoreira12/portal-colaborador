package br.com.portalcolaborador.colaborador.setor.repository;

import java.util.UUID;
import java.util.Optional;

import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import br.com.portalcolaborador.colaborador.setor.entity.Setor;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

/** Consultas por sigla recebem o valor previamente normalizado conforme o contrato. */
public interface SetorRepository extends JpaRepository<Setor, UUID>, JpaSpecificationExecutor<Setor> {

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select setor from Setor setor where setor.id = :id")
    Optional<Setor> findByIdForUpdate(@Param("id") UUID id);

    boolean existsBySigla(String sigla);

    boolean existsBySiglaAndIdNot(String sigla, UUID id);
}
