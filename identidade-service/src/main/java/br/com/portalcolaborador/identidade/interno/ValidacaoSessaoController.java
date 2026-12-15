package br.com.portalcolaborador.identidade.interno;
import jakarta.validation.Valid;
import org.springframework.http.*;
import org.springframework.web.bind.annotation.*;
import br.com.portalcolaborador.identidade.sessao.FluxoSessoes;
import br.com.portalcolaborador.identidade.autenticacao.CredenciaisInvalidasException;
@RestController
@RequestMapping("/internal/v1/sessoes")
public class ValidacaoSessaoController {
    private final FluxoSessoes sessoes;
    public ValidacaoSessaoController(FluxoSessoes sessoes) {this.sessoes=sessoes;}
    @PostMapping(value="/validacao",consumes=MediaType.APPLICATION_JSON_VALUE,produces=MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<ValidacaoSessaoResponse> validar(@Valid @RequestBody ValidacaoSessaoRequest request) {
        boolean valida;
        try {valida=sessoes.validar(request.pessoaId(),request.sid()).papel()==request.papel();}
        catch(CredenciaisInvalidasException invalid){valida=false;}
        return ResponseEntity.ok().cacheControl(CacheControl.noStore()).body(new ValidacaoSessaoResponse(valida));
    }
}
