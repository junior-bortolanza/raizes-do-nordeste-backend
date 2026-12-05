package br.com.raizesdonordeste.api.exception;

import br.com.raizesdonordeste.api.dto.ErroResponse;
import br.com.raizesdonordeste.application.AuditoriaService;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.time.Instant;
import java.util.List;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;

/** Monta o corpo de erro padrão; usado pelo @RestControllerAdvice e pelos handlers de segurança. */
@Component
public class ErroFactory {

    private final ObjectMapper objectMapper;

    public ErroFactory(ObjectMapper objectMapper) {
        this.objectMapper = objectMapper;
    }

    public ErroResponse criar(HttpServletRequest request, String codigo, String mensagem,
            List<ErroResponse.Detalhe> detalhes) {
        Object requestId = request.getAttribute(AuditoriaService.MDC_REQUEST_ID);
        return new ErroResponse(codigo, mensagem, detalhes == null ? List.of() : detalhes, Instant.now(),
                request.getRequestURI(), requestId == null ? null : requestId.toString());
    }

    public void escrever(HttpServletRequest request, HttpServletResponse response, int status, String codigo,
            String mensagem) throws IOException {
        response.setStatus(status);
        response.setContentType(MediaType.APPLICATION_JSON_VALUE);
        response.setCharacterEncoding("UTF-8");
        objectMapper.writeValue(response.getWriter(), criar(request, codigo, mensagem, null));
    }
}
