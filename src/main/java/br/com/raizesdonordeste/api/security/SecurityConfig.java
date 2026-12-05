package br.com.raizesdonordeste.api.security;

import br.com.raizesdonordeste.infrastructure.repository.UsuarioRepository;
import br.com.raizesdonordeste.infrastructure.security.JwtService;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;

@Configuration
public class SecurityConfig {

    @Bean
    public SecurityFilterChain filterChain(HttpSecurity http, JwtService jwt, UsuarioRepository usuarios,
            RestAuthenticationEntryPoint entryPoint, RestAccessDeniedHandler accessDenied) throws Exception {
        http
                .csrf(AbstractHttpConfigurer::disable)
                .formLogin(AbstractHttpConfigurer::disable)
                .httpBasic(AbstractHttpConfigurer::disable)
                .sessionManagement(s -> s.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .exceptionHandling(e -> e.authenticationEntryPoint(entryPoint).accessDeniedHandler(accessDenied))
                .authorizeHttpRequests(auth -> auth
                        .requestMatchers("/swagger-ui.html", "/swagger-ui/**", "/v3/api-docs/**",
                                "/v3/api-docs.yaml", "/actuator/health", "/actuator/health/**", "/error")
                        .permitAll()
                        .requestMatchers(HttpMethod.POST, "/auth/login").permitAll()
                        .requestMatchers(HttpMethod.POST, "/usuarios").permitAll()
                        .requestMatchers(HttpMethod.GET, "/unidades", "/unidades/*/cardapio").permitAll()
                        .requestMatchers(HttpMethod.POST, "/unidades").hasRole("ADMIN")
                        .requestMatchers(HttpMethod.PATCH, "/usuarios/*/perfil").hasRole("ADMIN")
                        .requestMatchers(HttpMethod.GET, "/usuarios/me").authenticated()
                        .requestMatchers(HttpMethod.DELETE, "/usuarios/me").authenticated()
                        .requestMatchers(HttpMethod.GET, "/produtos", "/produtos/*").authenticated()
                        .requestMatchers(HttpMethod.POST, "/produtos").hasAnyRole("GERENTE", "ADMIN")
                        .requestMatchers(HttpMethod.PUT, "/produtos/*").hasAnyRole("GERENTE", "ADMIN")
                        .requestMatchers(HttpMethod.PATCH, "/produtos/*/ativo").hasAnyRole("GERENTE", "ADMIN")
                        .requestMatchers(HttpMethod.GET, "/estoque", "/estoque/movimentos")
                        .hasAnyRole("GERENTE", "ADMIN")
                        .requestMatchers(HttpMethod.POST, "/estoque/movimentos").hasAnyRole("GERENTE", "ADMIN")
                        .requestMatchers(HttpMethod.POST, "/pedidos").hasAnyRole("CLIENTE", "ATENDENTE")
                        .requestMatchers(HttpMethod.GET, "/pedidos", "/pedidos/*", "/pedidos/*/pagamento")
                        .authenticated()
                        .requestMatchers(HttpMethod.PATCH, "/pedidos/*/status")
                        .hasAnyRole("COZINHA", "ATENDENTE", "GERENTE", "ADMIN")
                        .requestMatchers(HttpMethod.POST, "/pedidos/*/cancelamento").authenticated()
                        .requestMatchers(HttpMethod.GET, "/pedidos/*/historico")
                        .hasAnyRole("ATENDENTE", "GERENTE", "ADMIN")
                        .requestMatchers(HttpMethod.POST, "/pagamentos").authenticated()
                        .anyRequest().denyAll())
                .addFilterBefore(new JwtAuthFilter(jwt, usuarios), UsernamePasswordAuthenticationFilter.class);
        return http.build();
    }
}
