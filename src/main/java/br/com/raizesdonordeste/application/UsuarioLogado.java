package br.com.raizesdonordeste.application;

import br.com.raizesdonordeste.domain.enums.Perfil;
import java.util.UUID;

/** Usuário autenticado na requisição atual (extraído do token JWT e do banco). */
public record UsuarioLogado(UUID id, String email, Perfil perfil) {
}
