package br.com.raizesdonordeste.infrastructure.payment;

import br.com.raizesdonordeste.domain.enums.StatusPagamento;
import br.com.raizesdonordeste.domain.gateway.PagamentoGateway;
import br.com.raizesdonordeste.domain.gateway.PagamentoRequisicao;
import br.com.raizesdonordeste.domain.gateway.PagamentoResultado;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.concurrent.atomic.AtomicLong;
import org.springframework.stereotype.Component;

/** Gateway de pagamento simulado, determinístico e em processo (sem chamadas externas). */
@Component
public class MockPagamentoGateway implements PagamentoGateway {

    private final AtomicLong sequencia = new AtomicLong();
    private final ObjectMapper objectMapper;

    public MockPagamentoGateway(ObjectMapper objectMapper) {
        this.objectMapper = objectMapper;
    }

    @Override
    public PagamentoResultado processar(PagamentoRequisicao requisicao) {
        StatusPagamento status = resolverStatus(requisicao.simulacao());
        String transacaoId = "mock-" + sequencia.incrementAndGet();
        String mensagem = switch (status) {
            case APROVADO -> "Pagamento aprovado";
            case RECUSADO -> "Pagamento recusado";
            case PENDENTE -> "Pagamento pendente de confirmação";
            case ERRO -> "Erro ao processar pagamento no provedor";
        };

        Map<String, Object> enviado = new LinkedHashMap<>();
        enviado.put("pedidoId", requisicao.pedidoId());
        enviado.put("valor", requisicao.valor());
        enviado.put("metodo", requisicao.metodo());

        Map<String, Object> recebido = new LinkedHashMap<>();
        recebido.put("transacaoId", transacaoId);
        recebido.put("status", status);
        recebido.put("mensagem", mensagem);

        return new PagamentoResultado(transacaoId, status, mensagem, json(enviado), json(recebido));
    }

    private StatusPagamento resolverStatus(String simulacao) {
        if (simulacao == null || simulacao.isBlank()) {
            return StatusPagamento.APROVADO;
        }
        try {
            return StatusPagamento.valueOf(simulacao.trim().toUpperCase());
        } catch (IllegalArgumentException e) {
            return StatusPagamento.APROVADO;
        }
    }

    private String json(Object valor) {
        try {
            return objectMapper.writeValueAsString(valor);
        } catch (JsonProcessingException e) {
            return "{}";
        }
    }
}
