package br.com.portalcolaborador.identidade.autenticacao;
import java.util.List;
import java.util.UUID;
import br.com.portalcolaborador.identidade.conta.Papel;
/** Snapshot interno: requer revalidação transacional antes de qualquer sessão/emissão. */
public record IdentidadeAutenticada(UUID contaId,UUID pessoaId,Papel papel,long versaoConta,long versaoCredencial) {
    public List<String> authorities() { return List.of("ROLE_"+papel.name()); }
}
