package br.com.raizesdonordeste.api.security;

import br.com.raizesdonordeste.application.AuditoriaService;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.UUID;
import java.util.regex.Pattern;
import org.slf4j.MDC;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

/** Define o requestId (header X-Request-Id ou gerado) no MDC, no atributo da requisição e na resposta. */
@Component
@Order(Ordered.HIGHEST_PRECEDENCE)
public class RequestIdFilter extends OncePerRequestFilter {

    public static final String HEADER = "X-Request-Id";
    private static final Pattern VALIDO = Pattern.compile("[A-Za-z0-9._-]{1,60}");

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        String recebido = request.getHeader(HEADER);
        String requestId = recebido != null && VALIDO.matcher(recebido).matches() ? recebido
                : UUID.randomUUID().toString();
        MDC.put(AuditoriaService.MDC_REQUEST_ID, requestId);
        request.setAttribute(AuditoriaService.MDC_REQUEST_ID, requestId);
        response.setHeader(HEADER, requestId);
        try {
            chain.doFilter(request, response);
        } finally {
            MDC.remove(AuditoriaService.MDC_REQUEST_ID);
        }
    }
}
