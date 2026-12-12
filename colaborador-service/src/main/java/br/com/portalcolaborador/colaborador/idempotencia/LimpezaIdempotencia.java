package br.com.portalcolaborador.colaborador.idempotencia;
import java.time.Instant;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.validation.annotation.Validated;
@Service
@Validated
public class LimpezaIdempotencia {
    private final IdempotenciaRepository repository;
    public LimpezaIdempotencia(IdempotenciaRepository repository) { this.repository = repository; }
    @Transactional
    public int limparLote(@Min(1) @Max(1000) int limite) { return repository.limparLote(Instant.now(), limite); }
}
