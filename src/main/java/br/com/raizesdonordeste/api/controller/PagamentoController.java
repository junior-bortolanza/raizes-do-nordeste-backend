package br.com.raizesdonordeste.api.controller;

import br.com.raizesdonordeste.api.dto.PagamentoDto;
import br.com.raizesdonordeste.api.dto.PedidoDto;
import br.com.raizesdonordeste.application.PedidoService;
import br.com.raizesdonordeste.application.UsuarioLogado;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/pagamentos")
@Tag(name = "Pagamento", description = "Pagamento simulado (mock)")
public class PagamentoController {

    private final PedidoService service;

    public PagamentoController(PedidoService service) {
        this.service = service;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Nova tentativa de pagamento",
            description = "Permitido apenas para pedidos AGUARDANDO_PAGAMENTO (dono ou equipe). Retorna o pedido atualizado.")
    @ApiResponses({
            @ApiResponse(responseCode = "201", description = "Tentativa registrada"),
            @ApiResponse(responseCode = "404", description = "Pedido inexistente"),
            @ApiResponse(responseCode = "409", description = "TRANSICAO_INVALIDA")
    })
    public PedidoDto.Resposta pagar(@Valid @RequestBody PagamentoDto.NovoPagamentoRequest req,
            @AuthenticationPrincipal UsuarioLogado logado) {
        return service.retentarPagamento(req, logado);
    }
}
