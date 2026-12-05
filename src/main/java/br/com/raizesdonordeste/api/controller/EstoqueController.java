package br.com.raizesdonordeste.api.controller;

import br.com.raizesdonordeste.api.dto.EstoqueDto;
import br.com.raizesdonordeste.api.dto.PageResponse;
import br.com.raizesdonordeste.application.EstoqueService;
import br.com.raizesdonordeste.application.UsuarioLogado;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/estoque")
@Tag(name = "Estoque", description = "Saldo e movimentações (GERENTE, ADMIN)")
public class EstoqueController {

    private final EstoqueService service;

    public EstoqueController(EstoqueService service) {
        this.service = service;
    }

    @GetMapping
    @Operation(summary = "Consultar saldo", description = "Filtros opcionais: unidadeId e produtoId.")
    public List<EstoqueDto.SaldoResposta> consultar(@RequestParam(required = false) Long unidadeId,
            @RequestParam(required = false) Long produtoId) {
        return service.consultar(unidadeId, produtoId);
    }

    @PostMapping("/movimentos")
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Registrar movimento de estoque",
            description = "ENTRADA soma; SAIDA subtrai; AJUSTE soma (positivo) ou subtrai (negativo). "
                    + "Saldo nunca fica negativo.")
    @ApiResponses({
            @ApiResponse(responseCode = "201", description = "Movimento registrado"),
            @ApiResponse(responseCode = "400", description = "Dados inválidos"),
            @ApiResponse(responseCode = "404", description = "Unidade ou produto inexistente"),
            @ApiResponse(responseCode = "409", description = "ESTOQUE_INSUFICIENTE")
    })
    public EstoqueDto.MovimentoResposta movimentar(@Valid @org.springframework.web.bind.annotation.RequestBody
            EstoqueDto.MovimentoRequest req, @AuthenticationPrincipal UsuarioLogado logado) {
        return service.movimentar(req, logado);
    }

    @GetMapping("/movimentos")
    @Operation(summary = "Listar movimentos (paginado)")
    public PageResponse<EstoqueDto.MovimentoResposta> listarMovimentos(
            @RequestParam(required = false) Long unidadeId, @RequestParam(required = false) Long produtoId,
            @RequestParam(defaultValue = "0") int page, @RequestParam(defaultValue = "10") int limit) {
        return service.listarMovimentos(unidadeId, produtoId, Math.max(page, 0), Math.min(Math.max(limit, 1), 100));
    }
}
