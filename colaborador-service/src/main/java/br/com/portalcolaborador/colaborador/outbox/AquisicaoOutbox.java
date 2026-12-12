package br.com.portalcolaborador.colaborador.outbox;
import java.util.UUID;
public record AquisicaoOutbox(UUID eventId, UUID pessoaId, long versaoIntegracao, String payload,
        UUID token, long tentativas, boolean recuperada) { }
