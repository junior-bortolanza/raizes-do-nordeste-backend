package br.com.raizesdonordeste.domain.gateway;

import br.com.raizesdonordeste.domain.enums.StatusPagamento;

public record PagamentoResultado(String transacaoId, StatusPagamento status, String mensagem,
        String payloadEnviado, String payloadRecebido) {
}
