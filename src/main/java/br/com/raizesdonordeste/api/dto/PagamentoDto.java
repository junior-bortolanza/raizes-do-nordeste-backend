package br.com.raizesdonordeste.api.dto;

import br.com.raizesdonordeste.domain.entity.Pagamento;
import br.com.raizesdonordeste.domain.enums.StatusPagamento;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.UUID;

public final class PagamentoDto {

    private PagamentoDto() {
    }

    public record NovoPagamentoRequest(
            @NotNull(message = "pedidoId é obrigatório") UUID pedidoId,
            @NotBlank(message = "metodo é obrigatório") @Size(max = 20) String metodo,
            @Schema(description = "Força o resultado do mock (testes)", example = "APROVADO")
            @Pattern(regexp = "APROVADO|RECUSADO|PENDENTE|ERRO", message = "deve ser APROVADO, RECUSADO, PENDENTE ou ERRO")
            String simularPagamento) {
    }

    public record Resumo(String transacaoId, StatusPagamento status, String mensagem) {
    }

    public record Resposta(UUID id, UUID pedidoId, String transacaoId, BigDecimal valor, String metodo,
            StatusPagamento status, LocalDateTime criadoEm) {

        public static Resposta de(Pagamento p) {
            return new Resposta(p.getId(), p.getPedidoId(), p.getTransacaoIdExterno(), p.getValor(), p.getMetodo(),
                    p.getStatus(), p.getCriadoEm());
        }
    }
}
