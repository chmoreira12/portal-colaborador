package br.com.portalcolaborador.http;

import java.net.URI;
import java.security.Principal;
import br.com.portalcolaborador.colaborador.application.ComandosCadastrais;
import br.com.portalcolaborador.colaborador.common.dto.PageResponse;
import br.com.portalcolaborador.colaborador.common.http.*;
import br.com.portalcolaborador.colaborador.setor.dto.*;
import br.com.portalcolaborador.colaborador.setor.entity.SituacaoSetor;
import br.com.portalcolaborador.colaborador.setor.service.SetorService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.http.*;
import org.springframework.util.MultiValueMap;
import org.springframework.web.bind.annotation.*;

/** Fora do component scan; ativação produtiva depende da segurança real da M04. */
@RestController
@RequestMapping(path = "/api/v1/setores", produces = MediaType.APPLICATION_JSON_VALUE)
public class SetorController {
    private final SetorService setores;
    private final ComandosCadastrais comandos;
    public SetorController(SetorService setores, ComandosCadastrais comandos) { this.setores = setores; this.comandos = comandos; }
    @PostMapping(consumes = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<SetorResponse> cadastrarSetor(@Valid @RequestBody SetorCreateRequest body,
            Principal principal, HttpServletRequest request) {
        var result = comandos.cadastrarSetor(AtorHttp.contexto(principal, request), body);
        return ResponseEntity.created(URI.create("/api/v1/setores/" + result.id())).eTag(HeadersHttp.etag(result.versao())).body(result);
    }
    @GetMapping("/{id}")
    public ResponseEntity<SetorResponse> buscarSetor(@PathVariable String id) {
        var result = setores.buscarPorId(HeadersHttp.uuid(id));
        return ResponseEntity.ok().eTag(HeadersHttp.etag(result.versao())).body(result);
    }
    @GetMapping
    public ResponseEntity<PageResponse<SetorResumoResponse>> listarSetores(@RequestParam MultiValueMap<String, String> query) {
        var page = PaginacaoHttp.setores(query);
        var filtro = new SetorFiltro(PaginacaoHttp.unico(query, "nome"), PaginacaoHttp.unico(query, "sigla"),
                PaginacaoHttp.enumValue(PaginacaoHttp.unico(query, "situacao"), SituacaoSetor.class));
        return ResponseEntity.ok(setores.listar(filtro, page));
    }
    @PutMapping(path = "/{id}", consumes = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<SetorResponse> atualizarSetor(@PathVariable String id, @Valid @RequestBody SetorUpdateRequest body,
            HttpServletRequest request) {
        var result = setores.atualizar(HeadersHttp.uuid(id), HeadersHttp.versaoEsperada(request), body);
        return ResponseEntity.ok().eTag(HeadersHttp.etag(result.versao())).body(result);
    }
    @PatchMapping(path = "/{id}/situacao", consumes = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<SetorResponse> alterarSituacaoSetor(@PathVariable String id, @Valid @RequestBody SituacaoRequest body,
            HttpServletRequest request) {
        var result = setores.alterarSituacao(HeadersHttp.uuid(id), HeadersHttp.versaoEsperada(request), body);
        return ResponseEntity.ok().eTag(HeadersHttp.etag(result.versao())).body(result);
    }
}
