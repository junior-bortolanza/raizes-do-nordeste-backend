package br.com.raizesdonordeste.api.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import java.time.Instant;
import java.util.List;

@Schema(description = "Formato único de erro da API")
public record ErroResponse(String error, String message, List<Detalhe> details, Instant timestamp, String path,
        String requestId) {

    public record Detalhe(String field, String issue) {
    }
}
