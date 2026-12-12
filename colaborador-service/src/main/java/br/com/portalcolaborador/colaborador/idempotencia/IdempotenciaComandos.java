package br.com.portalcolaborador.colaborador.idempotencia;
import java.time.Instant;
import java.util.UUID;
import java.util.function.Supplier;
import br.com.portalcolaborador.colaborador.pessoa.dto.PessoaResponse;
import br.com.portalcolaborador.colaborador.setor.dto.SetorResponse;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import tools.jackson.databind.ObjectMapper;

@Service
public class IdempotenciaComandos {
    private final IdempotenciaRepository repository;
    private final EntradaCanonica canonical;
    private final ObjectMapper json;
    private final IdempotenciaProperties properties;
    public IdempotenciaComandos(IdempotenciaRepository repository, EntradaCanonica canonical, ObjectMapper json, IdempotenciaProperties properties) {
        this.repository = repository; this.canonical = canonical; this.json = json; this.properties = properties;
    }
    @Transactional(propagation = Propagation.MANDATORY)
    public <T> T executar(IdentidadeComando comando, Object entrada, Long versaoEsperada, Class<T> tipo, Supplier<T> operacao) {
        if (tipo != PessoaResponse.class && tipo != SetorResponse.class) { throw new IllegalArgumentException("Resultado de comando não permitido."); }
        repository.validarIsolamento();
        var hash = canonical.hash(entrada, versaoEsperada);
        var nomeTipo = tipo == PessoaResponse.class ? "PESSOA" : "SETOR";
        // Uma limpeza concorrente pode remover um resultado expirado entre INSERT e SELECT.
        // Reaquisição limitada: um resultado novo não está expirado e não será removido.
        for (int tentativa = 0; tentativa < 2; tentativa++) {
            var id = UUID.randomUUID();
            if (repository.reservar(id, comando, hash, nomeTipo)) {
                var resposta = operacao.get();
                var agora = Instant.now();
                var pessoaId = resposta instanceof PessoaResponse pessoa ? pessoa.id() : null;
                repository.concluir(id, json.writeValueAsString(resposta), pessoaId, agora, agora.plus(properties.getRetencao()));
                return resposta;
            }
            var rows = repository.bloquear(comando);
            if (!rows.isEmpty()) {
                var anterior = rows.getFirst();
                if (!hash.equals(anterior.hash()) || !nomeTipo.equals(anterior.tipo())) { throw new ChaveIdempotenciaConflitanteException(); }
                if (!"CONCLUIDA".equals(anterior.estado())) { throw new IllegalStateException("Comando ainda pendente."); }
                return json.readValue(anterior.resposta(), tipo);
            }
        }
        throw new IllegalStateException("Não foi possível adquirir a chave idempotente.");
    }
}
