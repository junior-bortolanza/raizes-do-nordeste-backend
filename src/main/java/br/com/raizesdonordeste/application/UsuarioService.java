package br.com.raizesdonordeste.application;

import br.com.raizesdonordeste.api.dto.UsuarioDto;
import br.com.raizesdonordeste.domain.entity.Usuario;
import br.com.raizesdonordeste.domain.enums.Perfil;
import br.com.raizesdonordeste.domain.exception.EmailJaCadastradoException;
import br.com.raizesdonordeste.domain.exception.RecursoNaoEncontradoException;
import br.com.raizesdonordeste.infrastructure.repository.UsuarioRepository;
import java.util.UUID;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class UsuarioService {

    private final UsuarioRepository usuarios;
    private final PasswordEncoder encoder;
    private final AuditoriaService auditoria;

    public UsuarioService(UsuarioRepository usuarios, PasswordEncoder encoder, AuditoriaService auditoria) {
        this.usuarios = usuarios;
        this.encoder = encoder;
        this.auditoria = auditoria;
    }

    @Transactional
    public UsuarioDto.Resposta criarCliente(UsuarioDto.CriarRequest req) {
        String email = req.email().trim().toLowerCase();
        if (usuarios.existsByEmail(email)) {
            throw new EmailJaCadastradoException("Já existe um usuário com o e-mail informado");
        }
        Usuario usuario = new Usuario(req.nome().trim(), email, req.telefone(), encoder.encode(req.senha()),
                Perfil.CLIENTE);
        try {
            usuario = usuarios.saveAndFlush(usuario);
        } catch (DataIntegrityViolationException e) {
            throw new EmailJaCadastradoException("Já existe um usuário com o e-mail informado");
        }
        auditoria.registrar(usuario.getId(), "USUARIO_CRIADO", "usuario", usuario.getId().toString(), null);
        return UsuarioDto.Resposta.de(usuario);
    }

    @Transactional(readOnly = true)
    public UsuarioDto.Resposta me(UsuarioLogado logado) {
        return UsuarioDto.Resposta.de(buscar(logado.id()));
    }

    @Transactional
    public UsuarioDto.Resposta alterarPerfil(UUID id, Perfil novoPerfil, UsuarioLogado logado) {
        Usuario usuario = buscar(id);
        Perfil anterior = usuario.getPerfil();
        usuario.setPerfil(novoPerfil);
        auditoria.registrar(logado.id(), "PERFIL_ALTERADO", "usuario", id.toString(),
                "perfil: " + anterior + " -> " + novoPerfil);
        return UsuarioDto.Resposta.de(usuario);
    }

    @Transactional
    public void anonimizar(UsuarioLogado logado) {
        Usuario usuario = buscar(logado.id());
        usuario.anonimizar();
        auditoria.registrar(logado.id(), "USUARIO_ANONIMIZADO", "usuario", logado.id().toString(), null);
    }

    private Usuario buscar(UUID id) {
        return usuarios.findById(id)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Usuário não encontrado: " + id));
    }
}
