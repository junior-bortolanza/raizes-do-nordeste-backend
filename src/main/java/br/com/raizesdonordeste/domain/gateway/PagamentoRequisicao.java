package br.com.raizesdonordeste.domain.gateway;

import java.math.BigDecimal;
import java.util.UUID;

/** simulacao (opcional) força o resultado do mock: APROVADO, RECUSADO, PENDENTE ou ERRO. */
public record PagamentoRequisicao(UUID pedidoId, BigDecimal valor, String metodo, String simulacao) {
}
