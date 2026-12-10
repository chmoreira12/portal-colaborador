package br.com.portalcolaborador.colaborador.setor.repository;

import java.util.UUID;

import br.com.portalcolaborador.colaborador.setor.entity.Setor;
import org.springframework.data.jpa.repository.JpaRepository;

/** Consultas por sigla recebem o valor previamente normalizado conforme o contrato. */
public interface SetorRepository extends JpaRepository<Setor, UUID> {

    boolean existsBySigla(String sigla);

    boolean existsBySiglaAndIdNot(String sigla, UUID id);
}
