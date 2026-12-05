package br.com.raizesdonordeste.api.controller;

import br.com.raizesdonordeste.api.dto.UnidadeDto;
import br.com.raizesdonordeste.application.UnidadeService;
import br.com.raizesdonordeste.application.UsuarioLogado;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.security.SecurityRequirements;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/unidades")
@Tag(name = "Unidades", description = "Unidades da rede e cardápio por unidade")
public class UnidadeController {

    private final UnidadeService service;

    public UnidadeController(UnidadeService service) {
        this.service = service;
    }

    @GetMapping
    @SecurityRequirements
    @Operation(summary = "Listar unidades ativas (público)")
    public List<UnidadeDto.Resposta> listar() {
        return service.listar();
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Criar unidade (ADMIN)")
    @ApiResponses({
            @ApiResponse(responseCode = "201", description = "Criada"),
            @ApiResponse(responseCode = "400", description = "Dados inválidos"),
            @ApiResponse(responseCode = "403", description = "Apenas ADMIN")
    })
    public UnidadeDto.Resposta criar(@Valid @RequestBody UnidadeDto.CriarRequest req,
            @AuthenticationPrincipal UsuarioLogado logado) {
        return service.criar(req, logado);
    }

    @GetMapping("/{id}/cardapio")
    @SecurityRequirements
    @Operation(summary = "Cardápio da unidade (público)",
            description = "Somente produtos ativos; 'disponivel' indica saldo > 0 na unidade.")
    public List<UnidadeDto.CardapioItem> cardapio(@PathVariable Long id,
            @Parameter(description = "Nome da categoria (opcional)") @RequestParam(required = false) String categoria) {
        return service.cardapio(id, categoria);
    }
}
