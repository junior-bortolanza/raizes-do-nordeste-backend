package br.com.raizesdonordeste.api.dto;

import br.com.raizesdonordeste.domain.entity.Produto;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;

public final class ProdutoDto {

    private ProdutoDto() {
    }

    public record SalvarRequest(
            @NotNull(message = "categoriaId é obrigatório") Long categoriaId,
            @NotBlank(message = "nome é obrigatório") @Size(max = 120) String nome,
            @Size(max = 500) String descricao,
            @NotNull(message = "preço é obrigatório") @DecimalMin(value = "0.00", message = "preço não pode ser negativo")
            @Digits(integer = 8, fraction = 2) BigDecimal preco) {
    }

    public record AtivoRequest(@NotNull(message = "ativo é obrigatório") Boolean ativo) {
    }

    public record Resposta(Long id, Long categoriaId, String categoria, String nome, String descricao,
            BigDecimal preco, boolean ativo) {

        public static Resposta de(Produto p) {
            return new Resposta(p.getId(), p.getCategoria().getId(), p.getCategoria().getNome(), p.getNome(),
                    p.getDescricao(), p.getPreco(), p.isAtivo());
        }
    }
}
