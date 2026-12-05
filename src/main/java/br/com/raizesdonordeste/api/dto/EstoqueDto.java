package br.com.raizesdonordeste.api.dto;

import br.com.raizesdonordeste.domain.entity.Estoque;
import br.com.raizesdonordeste.domain.entity.MovimentoEstoque;
import br.com.raizesdonordeste.domain.enums.TipoMovimento;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.time.LocalDateTime;
import java.util.UUID;

public final class EstoqueDto {

    private EstoqueDto() {
    }

    public record MovimentoRequest(
            @NotNull(message = "unidadeId é obrigatório") Long unidadeId,
            @NotNull(message = "produtoId é obrigatório") Long produtoId,
            @NotNull(message = "tipo é obrigatório (ENTRADA, SAIDA ou AJUSTE)") TipoMovimento tipo,
            @NotNull(message = "quantidade é obrigatória") Integer quantidade,
            @Size(max = 200) String motivo) {
    }

    public record SaldoResposta(Long unidadeId, Long produtoId, String produto, int saldo,
            LocalDateTime atualizadoEm) {

        public static SaldoResposta de(Estoque e, String nomeProduto) {
            return new SaldoResposta(e.getId().getUnidadeId(), e.getId().getProdutoId(), nomeProduto, e.getSaldo(),
                    e.getAtualizadoEm());
        }
    }

    public record MovimentoResposta(Long id, Long unidadeId, Long produtoId, UUID usuarioId, UUID pedidoId,
            TipoMovimento tipo, int quantidade, String motivo, LocalDateTime criadoEm, Integer saldoAtual) {

        public static MovimentoResposta de(MovimentoEstoque m, Integer saldoAtual) {
            return new MovimentoResposta(m.getId(), m.getUnidadeId(), m.getProdutoId(), m.getUsuarioId(),
                    m.getPedidoId(), m.getTipo(), m.getQuantidade(), m.getMotivo(), m.getCriadoEm(), saldoAtual);
        }
    }
}
