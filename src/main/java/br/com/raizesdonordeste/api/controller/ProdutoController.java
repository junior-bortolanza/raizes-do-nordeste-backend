package br.com.raizesdonordeste.api.controller;

import br.com.raizesdonordeste.api.dto.PageResponse;
import br.com.raizesdonordeste.api.dto.ProdutoDto;
import br.com.raizesdonordeste.application.ProdutoService;
import br.com.raizesdonordeste.application.UsuarioLogado;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/produtos")
@Tag(name = "Produtos", description = "Catálogo de produtos")
public class ProdutoController {

    private final ProdutoService service;

    public ProdutoController(ProdutoService service) {
        this.service = service;
    }

    @GetMapping
    @Operation(summary = "Listar produtos ativos (paginado)",
            description = "Parâmetros: page (base 0), limit (1..100) e categoria (nome).")
    public PageResponse<ProdutoDto.Resposta> listar(@RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int limit, @RequestParam(required = false) String categoria) {
        return service.listar(Math.max(page, 0), Math.min(Math.max(limit, 1), 100), categoria);
    }

    @GetMapping("/{id}")
    @Operation(summary = "Buscar produto por id")
    @ApiResponse(responseCode = "404", description = "RECURSO_NAO_ENCONTRADO")
    public ProdutoDto.Resposta buscar(@PathVariable Long id) {
        return service.buscar(id);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Criar produto (GERENTE, ADMIN)")
    @ApiResponses({
            @ApiResponse(responseCode = "201", description = "Criado"),
            @ApiResponse(responseCode = "400", description = "Dados inválidos"),
            @ApiResponse(responseCode = "403", description = "Perfil sem permissão")
    })
    public ProdutoDto.Resposta criar(@Valid @RequestBody ProdutoDto.SalvarRequest req,
            @AuthenticationPrincipal UsuarioLogado logado) {
        return service.criar(req, logado);
    }

    @PutMapping("/{id}")
    @Operation(summary = "Atualizar produto (GERENTE, ADMIN)", description = "Alteração de preço é auditada.")
    public ProdutoDto.Resposta atualizar(@PathVariable Long id, @Valid @RequestBody ProdutoDto.SalvarRequest req,
            @AuthenticationPrincipal UsuarioLogado logado) {
        return service.atualizar(id, req, logado);
    }

    @PatchMapping("/{id}/ativo")
    @Operation(summary = "Ativar/desativar produto (GERENTE, ADMIN)")
    public ProdutoDto.Resposta ativar(@PathVariable Long id, @Valid @RequestBody ProdutoDto.AtivoRequest req,
            @AuthenticationPrincipal UsuarioLogado logado) {
        return service.definirAtivo(id, req.ativo(), logado);
    }
}
