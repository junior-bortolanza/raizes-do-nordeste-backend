package br.com.raizesdonordeste.application;

import br.com.raizesdonordeste.domain.entity.Pagamento;
import br.com.raizesdonordeste.domain.gateway.PagamentoGateway;
import br.com.raizesdonordeste.domain.gateway.PagamentoRequisicao;
import br.com.raizesdonordeste.domain.gateway.PagamentoResultado;
import br.com.raizesdonordeste.infrastructure.repository.PagamentoRepository;
import java.math.BigDecimal;
import java.util.UUID;
import org.springframework.stereotype.Service;

/** Orquestra a chamada ao gateway e persiste a transação (payloads enviado/recebido). */
@Service
public class PagamentoService {

    private final PagamentoGateway gateway;
    private final PagamentoRepository pagamentos;

    public PagamentoService(PagamentoGateway gateway, PagamentoRepository pagamentos) {
        this.gateway = gateway;
        this.pagamentos = pagamentos;
    }

    public Pagamento cobrar(UUID pedidoId, BigDecimal valor, String metodo, String simulacao) {
        PagamentoResultado resultado = gateway.processar(new PagamentoRequisicao(pedidoId, valor, metodo, simulacao));
        return pagamentos.save(new Pagamento(pedidoId, resultado.transacaoId(), valor, metodo, resultado.status(),
                resultado.payloadEnviado(), resultado.payloadRecebido()));
    }
}
