package br.com.raizesdonordeste.api.security;

import br.com.raizesdonordeste.api.exception.ErroFactory;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.web.AuthenticationEntryPoint;
import org.springframework.stereotype.Component;

@Component
public class RestAuthenticationEntryPoint implements AuthenticationEntryPoint {

    private final ErroFactory erros;

    public RestAuthenticationEntryPoint(ErroFactory erros) {
        this.erros = erros;
    }

    @Override
    public void commence(HttpServletRequest request, HttpServletResponse response,
            AuthenticationException authException) throws IOException {
        erros.escrever(request, response, 401, "NAO_AUTENTICADO", "Autenticação necessária ou token inválido");
    }
}
