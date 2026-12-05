package br.com.raizesdonordeste.application;

import br.com.raizesdonordeste.api.dto.AuthDto;
import br.com.raizesdonordeste.domain.entity.Usuario;
import br.com.raizesdonordeste.domain.exception.CredenciaisInvalidasException;
import br.com.raizesdonordeste.infrastructure.repository.UsuarioRepository;
import br.com.raizesdonordeste.infrastructure.security.JwtService;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AuthService {

    private final UsuarioRepository usuarios;
    private final PasswordEncoder encoder;
    private final JwtService jwt;
    private final AuditoriaService auditoria;

    public AuthService(UsuarioRepository usuarios, PasswordEncoder encoder, JwtService jwt,
            AuditoriaService auditoria) {
        this.usuarios = usuarios;
        this.encoder = encoder;
        this.jwt = jwt;
        this.auditoria = auditoria;
    }

    @Transactional
    public AuthDto.TokenResponse login(AuthDto.LoginRequest req) {
        Usuario usuario = usuarios.findByEmail(req.email().trim().toLowerCase())
                .filter(Usuario::isAtivo)
                .filter(u -> encoder.matches(req.senha(), u.getSenhaHash()))
                .orElseThrow(CredenciaisInvalidasException::new);
        auditoria.registrar(usuario.getId(), "LOGIN", "usuario", usuario.getId().toString(), null);
        return new AuthDto.TokenResponse(jwt.gerar(usuario), "Bearer", jwt.getExpiracaoSegundos());
    }
}
