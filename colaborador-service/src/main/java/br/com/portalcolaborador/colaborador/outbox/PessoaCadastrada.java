package br.com.portalcolaborador.colaborador.outbox;
import java.time.Instant;
import com.fasterxml.jackson.annotation.JsonFormat;
import java.util.UUID;
import br.com.portalcolaborador.colaborador.pessoa.entity.*;

public record PessoaCadastrada(UUID eventId, String eventType, int schemaVersion, @JsonFormat(shape = JsonFormat.Shape.STRING) Instant occurredAt,
        String producer, UUID pessoaId, long aggregateVersion, UUID operationId, Dados data) {
    public record Dados(PapelPessoa papel, String emailCorporativo, SituacaoPessoa situacao) { }
    public static PessoaCadastrada de(Pessoa pessoa) {
        if (pessoa.getId() == null || pessoa.getCriadoEm() == null || !Long.valueOf(1).equals(pessoa.getVersaoIntegracao())) {
            throw new IllegalArgumentException("Cadastro persistido inicial obrigatório para gerar evento.");
        }
        return new PessoaCadastrada(UUID.randomUUID(), "PESSOA_CADASTRADA", 1, pessoa.getCriadoEm(),
                "colaborador-service", pessoa.getId(), pessoa.getVersaoIntegracao(), null,
                new Dados(pessoa.getPapel(), pessoa.getEmailCorporativo(), pessoa.getSituacao()));
    }
}
