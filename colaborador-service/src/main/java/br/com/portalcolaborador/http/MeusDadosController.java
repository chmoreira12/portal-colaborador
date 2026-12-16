package br.com.portalcolaborador.http;

import br.com.portalcolaborador.colaborador.application.ConsultaPropria;
import br.com.portalcolaborador.colaborador.common.http.EntradaHttpInvalidaException;
import br.com.portalcolaborador.colaborador.common.http.HeadersHttp;
import br.com.portalcolaborador.colaborador.pessoa.dto.MeusDadosResponse;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.http.CacheControl;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** Preparado fora do scan produtivo até M05.02. */
@RestController
@RequestMapping(path = "/api/v1/pessoas", produces = MediaType.APPLICATION_JSON_VALUE)
public class MeusDadosController {
    private final ConsultaPropria consulta;

    public MeusDadosController(ConsultaPropria consulta) {
        this.consulta = consulta;
    }

    @GetMapping("/me")
    public ResponseEntity<MeusDadosResponse> consultar(HttpServletRequest request) {
        if (!request.getParameterMap().isEmpty()) {
            throw new EntradaHttpInvalidaException();
        }
        var dados = consulta.consultar();
        return ResponseEntity.ok().cacheControl(CacheControl.noStore())
                .eTag(HeadersHttp.etag(dados.versao())).body(dados);
    }
}
