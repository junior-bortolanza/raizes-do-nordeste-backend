package br.com.raizesdonordeste.api.dto;

import br.com.raizesdonordeste.domain.enums.CanalPedido;
import br.com.raizesdonordeste.domain.enums.StatusPedido;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

public final class PedidoDto {

    private PedidoDto() {
    }

    public record ItemRequest(
            @NotNull(message = "produtoId é obrigatório") Long produtoId,
            @NotNull(message = "quantidade é obrigatória") @Min(value = 1, message = "quantidade deve ser >= 1")
            Integer quantidade) {
    }

    @Schema(description = "Criação de pedido. Totais enviados pelo cliente são ignorados; o servidor recalcula.")
    public record CriarRequest(
            @Schema(example = "APP") @NotNull(message = "canalPedido é obrigatório (APP, TOTEM, BALCAO, PICKUP, WEB)")
            CanalPedido canalPedido,
            @NotNull(message = "unidadeId é obrigatório") Long unidadeId,
            @NotEmpty(message = "itens é obrigatório") @Valid List<ItemRequest> itens,
            @Schema(example = "MOCK") @NotBlank(message = "formaPagamento é obrigatória") @Size(max = 20)
            String formaPagamento,
            @Schema(description = "Força o resultado do pagamento mock (testes)", example = "APROVADO")
            @Pattern(regexp = "APROVADO|RECUSADO|PENDENTE|ERRO", message = "deve ser APROVADO, RECUSADO, PENDENTE ou ERRO")
            String simularPagamento) {
    }

    public record ItemResposta(Long produtoId, int quantidade, BigDecimal precoUnitario) {
    }

    public record Resposta(UUID id, UUID usuarioId, CanalPedido canalPedido, Long unidadeId, StatusPedido status,
            BigDecimal subtotal, BigDecimal descontoCampanha, BigDecimal descontoPontos, BigDecimal total,
            String motivoCancelamento, List<ItemResposta> itens, PagamentoDto.Resumo pagamento,
            LocalDateTime criadoEm) {
    }

    public record StatusRequest(@NotNull(message = "status é obrigatório") StatusPedido status) {
    }

    public record CancelamentoRequest(
            @NotBlank(message = "motivo é obrigatório") @Size(max = 200) String motivo) {
    }

    public record HistoricoResposta(Long id, StatusPedido statusAnterior, StatusPedido statusNovo, UUID usuarioId,
            LocalDateTime criadoEm) {
    }
}
