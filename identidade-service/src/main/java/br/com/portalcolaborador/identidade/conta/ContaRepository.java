package br.com.portalcolaborador.identidade.conta;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
public interface ContaRepository extends JpaRepository<Conta,UUID> {
    Optional<Conta> findByPessoaId(UUID pessoaId);
    Optional<Conta> findByEmailCorporativo(String email);
}
