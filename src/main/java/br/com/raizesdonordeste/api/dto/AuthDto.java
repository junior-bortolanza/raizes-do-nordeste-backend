package br.com.raizesdonordeste.api.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import io.swagger.v3.oas.annotations.media.Schema;

public final class AuthDto {

    private AuthDto() {
    }

    @Schema(description = "Credenciais de login")
    public record LoginRequest(
            @Schema(example = "admin@raizes.com") @NotBlank(message = "e-mail é obrigatório") String email,
            @Schema(example = "Senha@123") @NotBlank(message = "senha é obrigatória") @Size(max = 72) String senha) {
    }

    public record TokenResponse(String accessToken, String tokenType, long expiresIn) {
    }
}
