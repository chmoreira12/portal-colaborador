package br.com.portalcolaborador.http;

import java.net.URI;
import java.security.Principal;
import br.com.portalcolaborador.colaborador.application.ComandosCadastrais;
import br.com.portalcolaborador.colaborador.common.dto.PageResponse;
import br.com.portalcolaborador.colaborador.common.http.*;
import br.com.portalcolaborador.colaborador.pessoa.dto.*;
import br.com.portalcolaborador.colaborador.pessoa.service.PessoaService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.http.*;
import org.springframework.util.MultiValueMap;
import org.springframework.web.bind.annotation.*;

/** Preparado, fora do scan principal; importação produtiva depende da M04. */
@RestController
@RequestMapping(path = "/api/v1/colaboradores", produces = MediaType.APPLICATION_JSON_VALUE)
public class ColaboradorController {
    private final PessoaService pessoas;
    private final ComandosCadastrais comandos;
    public ColaboradorController(PessoaService pessoas, ComandosCadastrais comandos) { this.pessoas = pessoas; this.comandos = comandos; }
    @ResponseStatus(HttpStatus.CREATED)
    @PostMapping(consumes = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<PessoaResponse> cadastrarColaborador(@Valid @RequestBody ColaboradorCreateRequest body,
            Principal principal, HttpServletRequest request) {
        var result = comandos.cadastrarColaborador(AtorHttp.contexto(principal, request), body);
        return ResponseEntity.created(URI.create("/api/v1/colaboradores/" + result.id())).cacheControl(CacheControl.noStore())
                .eTag(HeadersHttp.etag(result.versao())).body(result);
    }
    @GetMapping("/{id}")
    public ResponseEntity<PessoaResponse> buscarColaborador(@PathVariable("id") String id, Principal principal) {
        AtorHttp.ator(principal);
        var result = pessoas.buscarColaboradorPorId(HeadersHttp.uuid(id));
        return ResponseEntity.ok().cacheControl(CacheControl.noStore()).eTag(HeadersHttp.etag(result.versao())).body(result);
    }
    @GetMapping
    public ResponseEntity<PageResponse<PessoaResumoResponse>> listarColaboradores(@Valid @ModelAttribute PessoaFiltro filtro,
            @RequestParam MultiValueMap<String, String> query, Principal principal) {
        AtorHttp.ator(principal);
        var page = PaginacaoHttp.pessoas(query);
        PaginacaoHttp.unico(query, "nome");
        PaginacaoHttp.unico(query, "situacao");
        PaginacaoHttp.setorId(query);
        return ResponseEntity.ok().cacheControl(CacheControl.noStore()).body(pessoas.listarColaboradores(filtro, page));
    }
}
