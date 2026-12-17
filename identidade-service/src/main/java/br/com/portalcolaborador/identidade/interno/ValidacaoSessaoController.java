package br.com.portalcolaborador.identidade.interno;
import jakarta.validation.Valid;
import org.springframework.http.*;
import org.springframework.web.bind.annotation.*;
import br.com.portalcolaborador.identidade.sessao.ConsultaSessaoUsuario;
@RestController
@RequestMapping("/internal/v1/sessoes")
public class ValidacaoSessaoController {
    private final ConsultaSessaoUsuario sessoes;
    public ValidacaoSessaoController(ConsultaSessaoUsuario sessoes) {this.sessoes=sessoes;}
    @PostMapping(value="/validacao",consumes=MediaType.APPLICATION_JSON_VALUE,produces=MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<ValidacaoSessaoResponse> validar(@Valid @RequestBody ValidacaoSessaoRequest request) {
        boolean valida=sessoes.validar(request.pessoaId(),request.sid(),request.papel());
        return ResponseEntity.ok().cacheControl(CacheControl.noStore()).body(new ValidacaoSessaoResponse(valida));
    }
}
