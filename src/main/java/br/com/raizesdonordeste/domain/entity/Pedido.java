package br.com.raizesdonordeste.domain.entity;

import br.com.raizesdonordeste.domain.enums.CanalPedido;
import br.com.raizesdonordeste.domain.enums.StatusPedido;
import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.OneToMany;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@Entity
@Table(name = "pedido")
public class Pedido {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(name = "usuario_id", nullable = false, updatable = false)
    private UUID usuarioId;

    @Column(name = "unidade_id", nullable = false, updatable = false)
    private Long unidadeId;

    @Column(name = "campanha_id")
    private Long campanhaId;

    // Canal imutável após a criação (updatable = false).
    @Enumerated(EnumType.STRING)
    @Column(name = "canal_pedido", nullable = false, updatable = false, length = 20)
    private CanalPedido canalPedido;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private StatusPedido status = StatusPedido.CRIADO;

    @Column(nullable = false, precision = 10, scale = 2)
    private BigDecimal subtotal;

    @Column(name = "desconto_campanha", nullable = false, precision = 10, scale = 2)
    private BigDecimal descontoCampanha = BigDecimal.ZERO;

    @Column(name = "desconto_pontos", nullable = false, precision = 10, scale = 2)
    private BigDecimal descontoPontos = BigDecimal.ZERO;

    @Column(nullable = false, precision = 10, scale = 2)
    private BigDecimal total;

    @Column(name = "motivo_cancelamento", length = 200)
    private String motivoCancelamento;

    @Column(name = "idempotency_key", length = 80, unique = true)
    private String idempotencyKey;

    @Column(name = "criado_em", nullable = false)
    private LocalDateTime criadoEm = LocalDateTime.now();

    @OneToMany(mappedBy = "pedido", cascade = CascadeType.ALL, orphanRemoval = true, fetch = FetchType.EAGER)
    private List<ItemPedido> itens = new ArrayList<>();

    protected Pedido() {
    }

    public Pedido(UUID usuarioId, Long unidadeId, CanalPedido canalPedido, String idempotencyKey) {
        this.usuarioId = usuarioId;
        this.unidadeId = unidadeId;
        this.canalPedido = canalPedido;
        this.idempotencyKey = idempotencyKey;
    }

    public void adicionarItem(ItemPedido item) {
        item.setPedido(this);
        itens.add(item);
    }

    public void definirValores(BigDecimal subtotal, BigDecimal descontoCampanha, BigDecimal descontoPontos) {
        this.subtotal = subtotal;
        this.descontoCampanha = descontoCampanha;
        this.descontoPontos = descontoPontos;
        this.total = subtotal.subtract(descontoCampanha).subtract(descontoPontos);
    }

    public void setStatus(StatusPedido status) {
        this.status = status;
    }

    public void cancelar(String motivo) {
        this.status = StatusPedido.CANCELADO;
        this.motivoCancelamento = motivo;
    }

    public UUID getId() {
        return id;
    }

    public UUID getUsuarioId() {
        return usuarioId;
    }

    public Long getUnidadeId() {
        return unidadeId;
    }

    public Long getCampanhaId() {
        return campanhaId;
    }

    public CanalPedido getCanalPedido() {
        return canalPedido;
    }

    public StatusPedido getStatus() {
        return status;
    }

    public BigDecimal getSubtotal() {
        return subtotal;
    }

    public BigDecimal getDescontoCampanha() {
        return descontoCampanha;
    }

    public BigDecimal getDescontoPontos() {
        return descontoPontos;
    }

    public BigDecimal getTotal() {
        return total;
    }

    public String getMotivoCancelamento() {
        return motivoCancelamento;
    }

    public String getIdempotencyKey() {
        return idempotencyKey;
    }

    public LocalDateTime getCriadoEm() {
        return criadoEm;
    }

    public List<ItemPedido> getItens() {
        return itens;
    }
}
