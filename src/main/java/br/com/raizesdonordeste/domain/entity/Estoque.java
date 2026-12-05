package br.com.raizesdonordeste.domain.entity;

import br.com.raizesdonordeste.domain.exception.EstoqueInsuficienteException;
import jakarta.persistence.Column;
import jakarta.persistence.EmbeddedId;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import jakarta.persistence.Version;
import java.time.LocalDateTime;

@Entity
@Table(name = "estoque")
public class Estoque {

    @EmbeddedId
    private EstoqueId id;

    @Column(nullable = false)
    private int saldo;

    @Version
    @Column(name = "versao", nullable = false)
    private Integer versao;

    @Column(name = "atualizado_em", nullable = false)
    private LocalDateTime atualizadoEm = LocalDateTime.now();

    protected Estoque() {
    }

    public Estoque(Long unidadeId, Long produtoId) {
        this.id = new EstoqueId(unidadeId, produtoId);
        this.saldo = 0;
    }

    /** Aplica variação (positiva ou negativa) garantindo que o saldo nunca fique negativo. */
    public void aplicar(int variacao) {
        int novoSaldo = saldo + variacao;
        if (novoSaldo < 0) {
            throw new EstoqueInsuficienteException("Estoque insuficiente para o produto " + id.getProdutoId()
                    + " na unidade " + id.getUnidadeId() + " (saldo atual: " + saldo + ")");
        }
        this.saldo = novoSaldo;
        this.atualizadoEm = LocalDateTime.now();
    }

    public EstoqueId getId() {
        return id;
    }

    public int getSaldo() {
        return saldo;
    }

    public LocalDateTime getAtualizadoEm() {
        return atualizadoEm;
    }
}
