package br.com.raizesdonordeste.domain.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;
import java.io.Serializable;
import java.util.Objects;

@Embeddable
public class EstoqueId implements Serializable {

    @Column(name = "unidade_id")
    private Long unidadeId;

    @Column(name = "produto_id")
    private Long produtoId;

    protected EstoqueId() {
    }

    public EstoqueId(Long unidadeId, Long produtoId) {
        this.unidadeId = unidadeId;
        this.produtoId = produtoId;
    }

    public Long getUnidadeId() {
        return unidadeId;
    }

    public Long getProdutoId() {
        return produtoId;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (!(o instanceof EstoqueId outro)) {
            return false;
        }
        return Objects.equals(unidadeId, outro.unidadeId) && Objects.equals(produtoId, outro.produtoId);
    }

    @Override
    public int hashCode() {
        return Objects.hash(unidadeId, produtoId);
    }
}
