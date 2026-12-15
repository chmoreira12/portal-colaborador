package br.com.portalcolaborador.identidade.interno;
import java.util.UUID;
import jakarta.validation.constraints.NotNull;
import br.com.portalcolaborador.identidade.conta.Papel;
public record ValidacaoSessaoRequest(@NotNull UUID pessoaId,@NotNull UUID sid,@NotNull Papel papel,@NotNull UUID jti) {
    @com.fasterxml.jackson.annotation.JsonAnySetter
    public void campoDesconhecido(String nome,Object valor) {throw new IllegalArgumentException("CAMPO_NAO_PERMITIDO");}
}
