package br.com.raizesdonordeste.api.security;

import br.com.raizesdonordeste.api.exception.ErroFactory;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.web.access.AccessDeniedHandler;
import org.springframework.stereotype.Component;

@Component
public class RestAccessDeniedHandler implements AccessDeniedHandler {

    private final ErroFactory erros;

    public RestAccessDeniedHandler(ErroFactory erros) {
        this.erros = erros;
    }

    @Override
    public void handle(HttpServletRequest request, HttpServletResponse response,
            AccessDeniedException accessDeniedException) throws IOException {
        erros.escrever(request, response, 403, "ACESSO_NEGADO", "Acesso negado para este recurso");
    }
}
