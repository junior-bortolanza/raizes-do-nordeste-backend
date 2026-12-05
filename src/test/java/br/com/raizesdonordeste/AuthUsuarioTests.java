package br.com.raizesdonordeste;

import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.not;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.fasterxml.jackson.databind.JsonNode;
import java.util.Map;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MvcResult;

class AuthUsuarioTests extends ApiTestBase {

    @Test
    @DisplayName("T01 - login válido retorna 200 e token")
    void t01_loginValido() throws Exception {
        mvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post("/auth/login")
                .contentType(MediaType.APPLICATION_JSON)
                .content(om.writeValueAsString(Map.of("email", "admin@raizes.com", "senha", SENHA))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.accessToken").isNotEmpty())
                .andExpect(jsonPath("$.tokenType").value("Bearer"))
                .andExpect(jsonPath("$.expiresIn").value(3600));
    }

    @Test
    @DisplayName("Login com senha errada retorna 401 no formato padrão")
    void loginInvalido() throws Exception {
        postJson("/auth/login", null, Map.of("email", "admin@raizes.com", "senha", "errada"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.error").value("NAO_AUTENTICADO"))
                .andExpect(jsonPath("$.requestId").isNotEmpty());
    }

    @Test
    @DisplayName("T02 - cadastro de usuário retorna 201 sem senha na resposta")
    void t02_cadastroUsuario() throws Exception {
        String email = "novo" + System.nanoTime() + "@email.com";
        MvcResult r = postJson("/usuarios", null, Map.of("nome", "Novo Cliente", "email", email,
                "telefone", "81988887777", "senha", SENHA))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").isNotEmpty())
                .andExpect(jsonPath("$.perfil").value("CLIENTE"))
                .andExpect(jsonPath("$.senha").doesNotExist())
                .andExpect(jsonPath("$.senhaHash").doesNotExist())
                .andReturn();
        assertTrue(!r.getResponse().getContentAsString().contains("senha"));

        // o novo usuário consegue autenticar e consultar /usuarios/me
        String token = json(postJson("/auth/login", null, Map.of("email", email, "senha", SENHA)).andReturn())
                .get("accessToken").asText();
        getAuth("/usuarios/me", token).andExpect(status().isOk()).andExpect(jsonPath("$.email").value(email));
    }

    @Test
    @DisplayName("E-mail duplicado retorna 409 EMAIL_JA_CADASTRADO")
    void emailDuplicado() throws Exception {
        postJson("/usuarios", null, Map.of("nome", "Dup", "email", "cliente@raizes.com", "senha", SENHA))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.error").value("EMAIL_JA_CADASTRADO"));
    }

    @Test
    @DisplayName("T12 - e-mail inválido e senha curta retornam 400 com detalhes")
    void t12_emailInvalido() throws Exception {
        postJson("/usuarios", null, Map.of("nome", "X", "email", "nao-e-email", "senha", "123"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").value("VALIDACAO"))
                .andExpect(jsonPath("$.details[?(@.field=='email')]").isNotEmpty())
                .andExpect(jsonPath("$.details[?(@.field=='senha')]").isNotEmpty());
    }

    @Test
    @DisplayName("Anonimização (LGPD): DELETE /usuarios/me retorna 204 e desativa a conta")
    void anonimizacao() throws Exception {
        String email = "lgpd" + System.nanoTime() + "@email.com";
        postJson("/usuarios", null, Map.of("nome", "Lgpd", "email", email, "telefone", "8100000000", "senha", SENHA))
                .andExpect(status().isCreated());
        String token = json(postJson("/auth/login", null, Map.of("email", email, "senha", SENHA)).andReturn())
                .get("accessToken").asText();

        mvc.perform(comToken(delete("/usuarios/me"), token)).andExpect(status().isNoContent());

        Map<String, Object> linha = jdbc.queryForMap(
                "select nome, email, telefone, ativo, anonimizado_em from usuario where email like 'anon-%' "
                        + "and nome = 'Anonimizado' order by criado_em desc limit 1");
        assertEquals("Anonimizado", linha.get("nome"));
        assertTrue(linha.get("email").toString().endsWith("@anonimo.local"));
        assertEquals(false, linha.get("ativo"));
        assertNotNull(linha.get("anonimizado_em"));
        getAuth("/usuarios/me", token).andExpect(status().isUnauthorized());
    }

    @Test
    @DisplayName("PATCH /usuarios/{id}/perfil é exclusivo de ADMIN")
    void alterarPerfil() throws Exception {
        String email = "perfil" + System.nanoTime() + "@email.com";
        JsonNode criado = json(postJson("/usuarios", null, Map.of("nome", "P", "email", email, "senha", SENHA))
                .andReturn());
        String id = criado.get("id").asText();

        mvc.perform(comToken(org.springframework.test.web.servlet.request.MockMvcRequestBuilders
                .patch("/usuarios/" + id + "/perfil").contentType(MediaType.APPLICATION_JSON)
                .content("{\"perfil\":\"ATENDENTE\"}"), gerente())).andExpect(status().isForbidden());
        mvc.perform(comToken(org.springframework.test.web.servlet.request.MockMvcRequestBuilders
                .patch("/usuarios/" + id + "/perfil").contentType(MediaType.APPLICATION_JSON)
                .content("{\"perfil\":\"ATENDENTE\"}"), admin()))
                .andExpect(status().isOk()).andExpect(jsonPath("$.perfil").value("ATENDENTE"));
    }

    @Test
    @DisplayName("Cardápio e unidades são públicos; cardápio marca disponibilidade por saldo")
    void cardapioPublico() throws Exception {
        long unidade = unidadeId();
        long produto = criarProduto("10.00"); // sem estoque na unidade
        mvc.perform(get("/unidades")).andExpect(status().isOk()).andExpect(jsonPath("$", not(hasSize(0))));
        MvcResult r = mvc.perform(get("/unidades/" + unidade + "/cardapio")).andExpect(status().isOk()).andReturn();
        boolean encontrado = false;
        for (JsonNode item : json(r)) {
            if (item.get("produtoId").asLong() == produto) {
                encontrado = true;
                assertEquals(false, item.get("disponivel").asBoolean());
            }
        }
        assertTrue(encontrado);
        entrada(unidade, produto, 3);
        r = mvc.perform(get("/unidades/" + unidade + "/cardapio")).andReturn();
        for (JsonNode item : json(r)) {
            if (item.get("produtoId").asLong() == produto) {
                assertEquals(true, item.get("disponivel").asBoolean());
            }
        }
        mvc.perform(get("/unidades/999999/cardapio")).andExpect(status().isNotFound());
    }
}
