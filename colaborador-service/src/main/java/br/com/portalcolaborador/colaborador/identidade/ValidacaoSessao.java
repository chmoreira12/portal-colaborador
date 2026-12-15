package br.com.portalcolaborador.colaborador.identidade;
import java.util.UUID;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.service.annotation.*;
public interface ValidacaoSessao {
    @PostExchange(url="/internal/v1/sessoes/validacao",contentType="application/json",accept="application/json")
    Resposta validar(@RequestBody Entrada entrada);
    record Entrada(UUID pessoaId,UUID sid,String papel,UUID jti) { }
    record Resposta(Boolean valida) { }
}
