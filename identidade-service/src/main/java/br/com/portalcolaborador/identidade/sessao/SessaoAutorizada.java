package br.com.portalcolaborador.identidade.sessao;
import java.time.Instant;
import java.util.UUID;
import br.com.portalcolaborador.identidade.conta.Papel;
public record SessaoAutorizada(UUID contaId,UUID pessoaId,UUID sessaoId,Papel papel,Instant expiraInatividadeEm,Instant expiraAbsolutaEm) { }
