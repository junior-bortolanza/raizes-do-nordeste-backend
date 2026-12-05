package br.com.raizesdonordeste.domain.gateway;

/** Porta de saída para o provedor de pagamento (implementação mock em infrastructure.payment). */
public interface PagamentoGateway {

    PagamentoResultado processar(PagamentoRequisicao requisicao);
}
