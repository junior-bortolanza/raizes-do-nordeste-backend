package br.com.raizesdonordeste.api.dto;

import br.com.raizesdonordeste.domain.entity.Unidade;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;

public final class UnidadeDto {

    private UnidadeDto() {
    }

    public record CriarRequest(
            @NotBlank(message = "nome é obrigatório") @Size(max = 100) String nome,
            @NotBlank(message = "cidade é obrigatória") @Size(max = 80) String cidade,
            @NotBlank(message = "uf é obrigatória") @Size(min = 2, max = 2, message = "uf deve ter 2 letras") String uf) {
    }

    public record Resposta(Long id, String nome, String cidade, String uf, boolean ativa) {

        public static Resposta de(Unidade u) {
            return new Resposta(u.getId(), u.getNome(), u.getCidade(), u.getUf(), u.isAtiva());
        }
    }

    public record CardapioItem(Long produtoId, String nome, String descricao, BigDecimal preco, String categoria,
            boolean disponivel) {
    }
}
