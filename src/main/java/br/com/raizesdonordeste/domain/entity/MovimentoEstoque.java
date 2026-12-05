package br.com.raizesdonordeste.domain.entity;

import br.com.raizesdonordeste.domain.enums.TipoMovimento;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.LocalDateTime;
import java.util.UUID;

@Entity
@Table(name = "movimento_estoque")
public class MovimentoEstoque {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "unidade_id", nullable = false)
    private Long unidadeId;

    @Column(name = "produto_id", nullable = false)
    private Long produtoId;

    @Column(name = "usuario_id")
    private UUID usuarioId;

    @Column(name = "pedido_id")
    private UUID pedidoId;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 10)
    private TipoMovimento tipo;

    @Column(nullable = false)
    private int quantidade;

    @Column(length = 200)
    private String motivo;

    @Column(name = "criado_em", nullable = false)
    private LocalDateTime criadoEm = LocalDateTime.now();

    protected MovimentoEstoque() {
    }

    public MovimentoEstoque(Long unidadeId, Long produtoId, UUID usuarioId, UUID pedidoId, TipoMovimento tipo,
            int quantidade, String motivo) {
        this.unidadeId = unidadeId;
        this.produtoId = produtoId;
        this.usuarioId = usuarioId;
        this.pedidoId = pedidoId;
        this.tipo = tipo;
        this.quantidade = quantidade;
        this.motivo = motivo;
    }

    public Long getId() {
        return id;
    }

    public Long getUnidadeId() {
        return unidadeId;
    }

    public Long getProdutoId() {
        return produtoId;
    }

    public UUID getUsuarioId() {
        return usuarioId;
    }

    public UUID getPedidoId() {
        return pedidoId;
    }

    public TipoMovimento getTipo() {
        return tipo;
    }

    public int getQuantidade() {
        return quantidade;
    }

    public String getMotivo() {
        return motivo;
    }

    public LocalDateTime getCriadoEm() {
        return criadoEm;
    }
}
