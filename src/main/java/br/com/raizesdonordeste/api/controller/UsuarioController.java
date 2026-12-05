package br.com.raizesdonordeste.api.controller;

import br.com.raizesdonordeste.api.dto.UsuarioDto;
import br.com.raizesdonordeste.application.UsuarioLogado;
import br.com.raizesdonordeste.application.UsuarioService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.security.SecurityRequirements;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/usuarios")
@Tag(name = "Usuários", description = "Cadastro, perfil e anonimização (LGPD)")
public class UsuarioController {

    private final UsuarioService service;

    public UsuarioController(UsuarioService service) {
        this.service = service;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @SecurityRequirements
    @Operation(summary = "Cadastrar cliente", description = "Cria um usuário com perfil CLIENTE. Não retorna a senha.")
    @ApiResponses({
            @ApiResponse(responseCode = "201", description = "Criado"),
            @ApiResponse(responseCode = "400", description = "Dados inválidos"),
            @ApiResponse(responseCode = "409", description = "EMAIL_JA_CADASTRADO")
    })
    public UsuarioDto.Resposta criar(@Valid @RequestBody UsuarioDto.CriarRequest req) {
        return service.criarCliente(req);
    }

    @GetMapping("/me")
    @Operation(summary = "Dados do usuário autenticado")
    public UsuarioDto.Resposta me(@AuthenticationPrincipal UsuarioLogado logado) {
        return service.me(logado);
    }

    @PatchMapping("/{id}/perfil")
    @Operation(summary = "Alterar perfil (ADMIN)")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Perfil alterado"),
            @ApiResponse(responseCode = "403", description = "Apenas ADMIN"),
            @ApiResponse(responseCode = "404", description = "Usuário não encontrado")
    })
    public UsuarioDto.Resposta alterarPerfil(@PathVariable UUID id,
            @Valid @RequestBody UsuarioDto.PerfilRequest req, @AuthenticationPrincipal UsuarioLogado logado) {
        return service.alterarPerfil(id, req.perfil(), logado);
    }

    @DeleteMapping("/me")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Operation(summary = "Anonimizar a própria conta (LGPD)",
            description = "Remove dados pessoais e desativa a conta, preservando o histórico de pedidos.")
    public void anonimizar(@AuthenticationPrincipal UsuarioLogado logado) {
        service.anonimizar(logado);
    }
}
