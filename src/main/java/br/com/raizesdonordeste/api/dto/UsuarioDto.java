package br.com.raizesdonordeste.api.dto;

import br.com.raizesdonordeste.domain.entity.Usuario;
import br.com.raizesdonordeste.domain.enums.Perfil;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.time.LocalDateTime;
import java.util.UUID;

public final class UsuarioDto {

    private UsuarioDto() {
    }

    public record CriarRequest(
            @Schema(example = "Maria da Silva") @NotBlank(message = "nome é obrigatório") @Size(max = 120) String nome,
            @Schema(example = "maria@email.com") @NotBlank(message = "e-mail é obrigatório")
            @Email(message = "e-mail inválido") @Size(max = 160) String email,
            @Schema(example = "81988887777") @Size(max = 20) String telefone,
            @Schema(example = "Senha@123") @NotBlank(message = "senha é obrigatória")
            @Size(min = 8, max = 72, message = "senha deve ter entre 8 e 72 caracteres") String senha) {
    }

    public record PerfilRequest(@NotNull(message = "perfil é obrigatório") Perfil perfil) {
    }

    public record Resposta(UUID id, String nome, String email, String telefone, Long unidadeId, Perfil perfil,
            boolean ativo, LocalDateTime criadoEm) {

        public static Resposta de(Usuario u) {
            return new Resposta(u.getId(), u.getNome(), u.getEmail(), u.getTelefone(), u.getUnidadeId(),
                    u.getPerfil(), u.isAtivo(), u.getCriadoEm());
        }
    }
}
