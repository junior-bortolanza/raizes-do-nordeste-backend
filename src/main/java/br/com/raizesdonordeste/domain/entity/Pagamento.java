package br.com.raizesdonordeste.domain.entity;

import br.com.raizesdonordeste.domain.enums.StatusPagamento;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.UUID;

@Entity
@Table(name = "pagamento")
public class Pagamento {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(name = "pedido_id", nullable = false)
    private UUID pedidoId;

    @Column(name = "transacao_id_externo", length = 80)
    private String transacaoIdExterno;

    @Column(nullable = false, precision = 10, scale = 2)
    private BigDecimal valor;

    @Column(nullable = false, length = 20)
    private String metodo;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private StatusPagamento status;

    @Column(name = "payload_enviado", columnDefinition = "text")
    private String payloadEnviado;

    @Column(name = "payload_recebido", columnDefinition = "text")
    private String payloadRecebido;

    @Column(name = "criado_em", nullable = false)
    private LocalDateTime criadoEm = LocalDateTime.now(ZoneId.systemDefault());

    protected Pagamento() {
    }

    public Pagamento(UUID pedidoId, String transacaoIdExterno, BigDecimal valor, String metodo,
            StatusPagamento status, String payloadEnviado, String payloadRecebido) {
        this.pedidoId = pedidoId;
        this.transacaoIdExterno = transacaoIdExterno;
        this.valor = valor;
        this.metodo = metodo;
        this.status = status;
        this.payloadEnviado = payloadEnviado;
        this.payloadRecebido = payloadRecebido;
    }

    public UUID getId() {
        return id;
    }

    public UUID getPedidoId() {
        return pedidoId;
    }

    public String getTransacaoIdExterno() {
        return transacaoIdExterno;
    }

    public BigDecimal getValor() {
        return valor;
    }

    public String getMetodo() {
        return metodo;
    }

    public StatusPagamento getStatus() {
        return status;
    }

    public String getPayloadEnviado() {
        return payloadEnviado;
    }

    public String getPayloadRecebido() {
        return payloadRecebido;
    }

    public LocalDateTime getCriadoEm() {
        return criadoEm;
    }
}
