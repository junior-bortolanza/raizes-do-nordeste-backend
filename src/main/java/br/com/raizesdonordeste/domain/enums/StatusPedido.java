package br.com.raizesdonordeste.domain.enums;

public enum StatusPedido {
    CRIADO, AGUARDANDO_PAGAMENTO, EM_PREPARO, PRONTO, ENTREGUE, CANCELADO;

    /** Transições operacionais (cozinha/atendimento) permitidas pelo PATCH de status. */
    public boolean permiteAvancarPara(StatusPedido novo) {
        return (this == EM_PREPARO && novo == PRONTO) || (this == PRONTO && novo == ENTREGUE);
    }

    public boolean permiteCancelamento() {
        return this == CRIADO || this == AGUARDANDO_PAGAMENTO || this == EM_PREPARO;
    }

    public boolean antesDoPreparo() {
        return this == CRIADO || this == AGUARDANDO_PAGAMENTO;
    }
}
