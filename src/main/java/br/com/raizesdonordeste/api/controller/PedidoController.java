package br.com.raizesdonordeste.api.controller;

import br.com.raizesdonordeste.api.dto.PageResponse;
import br.com.raizesdonordeste.api.dto.PagamentoDto;
import br.com.raizesdonordeste.api.dto.PedidoDto;
import br.com.raizesdonordeste.application.PedidoService;
import br.com.raizesdonordeste.application.UsuarioLogado;
import br.com.raizesdonordeste.domain.enums.CanalPedido;
import br.com.raizesdonordeste.domain.enums.StatusPagamento;
import br.com.raizesdonordeste.domain.enums.StatusPedido;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.net.URI;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/pedidos")
@Tag(name = "Pedidos", description = "Fluxo A: pedido -> pagamento mock -> status")
public class PedidoController {

    private final PedidoService service;

    public PedidoController(PedidoService service) {
        this.service = service;
    }

    @PostMapping
    @Operation(summary = "Criar pedido (CLIENTE, ATENDENTE)",
            description = "Valida produtos, calcula totais no servidor, baixa estoque (bloqueio pessimista) e cobra via "
                    + "gateway mock, tudo em uma transação. Respostas: 201 (aprovado ou recusado - neste caso o pedido "
                    + "vem CANCELADO e pagamento.status=RECUSADO), 202 (pagamento PENDENTE/ERRO; pedido fica "
                    + "AGUARDANDO_PAGAMENTO) e 200 (mesma Idempotency-Key: retorna o pedido original).")
    @ApiResponses({
            @ApiResponse(responseCode = "201", description = "Pedido criado"),
            @ApiResponse(responseCode = "202", description = "Pagamento pendente/erro"),
            @ApiResponse(responseCode = "200", description = "Reaproveitado pela Idempotency-Key"),
            @ApiResponse(responseCode = "400", description = "Dados inválidos (ex.: canalPedido ausente)"),
            @ApiResponse(responseCode = "404", description = "Unidade ou produto inexistente/inativo"),
            @ApiResponse(responseCode = "409", description = "ESTOQUE_INSUFICIENTE")
    })
    public ResponseEntity<PedidoDto.Resposta> criar(@Valid @RequestBody PedidoDto.CriarRequest req,
            @RequestHeader(value = "Idempotency-Key", required = false) String idempotencyKey,
            @AuthenticationPrincipal UsuarioLogado logado) {
        PedidoService.Resultado r = service.criar(req, idempotencyKey, logado);
        if (r.reaproveitado()) {
            return ResponseEntity.ok(r.pedido());
        }
        StatusPagamento pg = r.pedido().pagamento() == null ? null : r.pedido().pagamento().status();
        if (pg == StatusPagamento.PENDENTE || pg == StatusPagamento.ERRO) {
            return ResponseEntity.status(HttpStatus.ACCEPTED).body(r.pedido());
        }
        return ResponseEntity.created(URI.create("/pedidos/" + r.pedido().id())).body(r.pedido());
    }

    @GetMapping
    @Operation(summary = "Listar pedidos (paginado)",
            description = "CLIENTE vê apenas os próprios; equipe vê todos. Filtros: canalPedido, status, de, ate (yyyy-MM-dd).")
    public PageResponse<PedidoDto.Resposta> listar(@RequestParam(required = false) CanalPedido canalPedido,
            @RequestParam(required = false) StatusPedido status,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate de,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate ate,
            @RequestParam(defaultValue = "0") int page, @RequestParam(defaultValue = "10") int limit,
            @AuthenticationPrincipal UsuarioLogado logado) {
        return service.listar(canalPedido, status, de, ate, Math.max(page, 0), Math.min(Math.max(limit, 1), 100),
                logado);
    }

    @GetMapping("/{id}")
    @Operation(summary = "Detalhar pedido (dono ou equipe)")
    @ApiResponses({
            @ApiResponse(responseCode = "403", description = "Pedido de outro cliente"),
            @ApiResponse(responseCode = "404", description = "RECURSO_NAO_ENCONTRADO")
    })
    public PedidoDto.Resposta buscar(@PathVariable UUID id, @AuthenticationPrincipal UsuarioLogado logado) {
        return service.buscar(id, logado);
    }

    @PatchMapping("/{id}/status")
    @Operation(summary = "Atualizar status",
            description = "EM_PREPARO->PRONTO (COZINHA, GERENTE, ADMIN); PRONTO->ENTREGUE (ATENDENTE, GERENTE, ADMIN). "
                    + "Demais transições: 409 TRANSICAO_INVALIDA.")
    public PedidoDto.Resposta atualizarStatus(@PathVariable UUID id,
            @Valid @RequestBody PedidoDto.StatusRequest req, @AuthenticationPrincipal UsuarioLogado logado) {
        return service.atualizarStatus(id, req.status(), logado);
    }

    @PostMapping("/{id}/cancelamento")
    @Operation(summary = "Cancelar pedido",
            description = "ATENDENTE/GERENTE/ADMIN: de CRIADO, AGUARDANDO_PAGAMENTO ou EM_PREPARO. CLIENTE (dono): "
                    + "apenas antes de EM_PREPARO. Estoque é estornado.")
    public PedidoDto.Resposta cancelar(@PathVariable UUID id, @Valid @RequestBody PedidoDto.CancelamentoRequest req,
            @AuthenticationPrincipal UsuarioLogado logado) {
        return service.cancelar(id, req.motivo(), logado);
    }

    @GetMapping("/{id}/historico")
    @Operation(summary = "Histórico de status (ATENDENTE, GERENTE, ADMIN)")
    public List<PedidoDto.HistoricoResposta> historico(@PathVariable UUID id) {
        return service.historico(id);
    }

    @GetMapping("/{id}/pagamento")
    @Operation(summary = "Consultar pagamento do pedido (dono ou equipe)")
    public PagamentoDto.Resposta pagamento(@PathVariable UUID id, @AuthenticationPrincipal UsuarioLogado logado) {
        return service.consultarPagamento(id, logado);
    }
}
