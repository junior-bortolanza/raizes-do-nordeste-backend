package br.com.raizesdonordeste.api.security;

import br.com.raizesdonordeste.application.UsuarioLogado;
import br.com.raizesdonordeste.domain.entity.Usuario;
import br.com.raizesdonordeste.infrastructure.repository.UsuarioRepository;
import br.com.raizesdonordeste.infrastructure.security.JwtService;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.List;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.filter.OncePerRequestFilter;

/** Autentica via Bearer JWT. Token inválido/ausente apenas deixa a requisição anônima (o entry point responde 401). */
public class JwtAuthFilter extends OncePerRequestFilter {

    private final JwtService jwt;
    private final UsuarioRepository usuarios;

    public JwtAuthFilter(JwtService jwt, UsuarioRepository usuarios) {
        this.jwt = jwt;
        this.usuarios = usuarios;
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        String header = request.getHeader("Authorization");
        if (header != null && header.startsWith("Bearer ")) {
            jwt.validar(header.substring(7).trim())
                    .flatMap(usuarios::findById)
                    .filter(Usuario::isAtivo)
                    .ifPresent(u -> {
                        UsuarioLogado logado = new UsuarioLogado(u.getId(), u.getEmail(), u.getPerfil());
                        var auth = new UsernamePasswordAuthenticationToken(logado, null,
                                List.of(new SimpleGrantedAuthority("ROLE_" + u.getPerfil().name())));
                        SecurityContextHolder.getContext().setAuthentication(auth);
                    });
        }
        chain.doFilter(request, response);
    }
}
