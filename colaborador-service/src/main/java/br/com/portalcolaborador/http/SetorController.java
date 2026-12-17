package br.com.portalcolaborador.http;

import java.net.URI;
import java.security.Principal;
import br.com.portalcolaborador.colaborador.application.AdministracaoCadastral;
import br.com.portalcolaborador.colaborador.common.dto.PageResponse;
import br.com.portalcolaborador.colaborador.common.http.*;
import br.com.portalcolaborador.colaborador.setor.dto.*;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.http.*;
import org.springframework.util.MultiValueMap;
import org.springframework.web.bind.annotation.*;

/** Fora do scan produtivo até M05; delega exclusivamente à fronteira administrativa protegida. */
@RestController
@RequestMapping(path = "/api/v1/setores", produces = MediaType.APPLICATION_JSON_VALUE)
public class SetorController {
    private final AdministracaoCadastral administracao;
    public SetorController(AdministracaoCadastral administracao) { this.administracao = administracao; }
    @ResponseStatus(HttpStatus.CREATED)
    @PostMapping(consumes = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<SetorResponse> cadastrarSetor(@Valid @RequestBody SetorCreateRequest body,
            Principal principal, HttpServletRequest request) {
        var result = administracao.cadastrarSetor(AtorHttp.contexto(principal, request), body);
        return ResponseEntity.created(URI.create("/api/v1/setores/" + result.id())).eTag(HeadersHttp.etag(result.versao())).body(result);
    }
    @GetMapping("/{id}")
    public ResponseEntity<SetorResponse> buscarSetor(@PathVariable("id") String id, Principal principal) {
        AtorHttp.ator(principal);
        var result = administracao.buscarSetor(HeadersHttp.uuid(id));
        return ResponseEntity.ok().eTag(HeadersHttp.etag(result.versao())).body(result);
    }
    @GetMapping
    public ResponseEntity<PageResponse<SetorResumoResponse>> listarSetores(@Valid @ModelAttribute SetorFiltro filtro,
            @RequestParam MultiValueMap<String, String> query, Principal principal) {
        AtorHttp.ator(principal);
        var page = PaginacaoHttp.setores(query);
        PaginacaoHttp.unico(query, "nome");
        PaginacaoHttp.unico(query, "sigla");
        PaginacaoHttp.unico(query, "situacao");
        return ResponseEntity.ok(administracao.listarSetores(filtro, page));
    }
    @PutMapping(path = "/{id}", consumes = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<SetorResponse> atualizarSetor(@PathVariable("id") String id, @Valid @RequestBody SetorUpdateRequest body,
            HttpServletRequest request, Principal principal) {
        AtorHttp.ator(principal);
        var result = administracao.atualizarSetor(HeadersHttp.uuid(id), HeadersHttp.versaoEsperada(request), body);
        return ResponseEntity.ok().eTag(HeadersHttp.etag(result.versao())).body(result);
    }
    @PatchMapping(path = "/{id}/situacao", consumes = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<SetorResponse> alterarSituacaoSetor(@PathVariable("id") String id, @Valid @RequestBody SituacaoRequest body,
            HttpServletRequest request, Principal principal) {
        AtorHttp.ator(principal);
        var result = administracao.alterarSituacaoSetor(HeadersHttp.uuid(id), HeadersHttp.versaoEsperada(request), body);
        return ResponseEntity.ok().eTag(HeadersHttp.etag(result.versao())).body(result);
    }
}
