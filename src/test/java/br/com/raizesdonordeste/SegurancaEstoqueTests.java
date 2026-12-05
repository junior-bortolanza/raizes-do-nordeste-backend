package br.com.raizesdonordeste;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.Map;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;

class SegurancaEstoqueTests extends ApiTestBase {

    @Test
    @DisplayName("T03 - listar produtos paginado retorna 200")
    void t03_listarProdutosPaginado() throws Exception {
        criarProduto("5.00");
        getAuth("/produtos?page=0&limit=2", cliente())
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content.length()").value(2))
                .andExpect(jsonPath("$.page").value(0))
                .andExpect(jsonPath("$.limit").value(2))
                .andExpect(jsonPath("$.totalElements").isNumber())
                .andExpect(jsonPath("$.totalPages").isNumber());
        getAuth("/produtos?categoria=bebidas", cliente()).andExpect(status().isOk())
                .andExpect(jsonPath("$.content[0].categoria").value("Bebidas"));
    }

    @Test
    @DisplayName("T04 - entrada de estoque (GERENTE) retorna 201 e saldo atualizado")
    void t04_entradaEstoque() throws Exception {
        long produto = criarProduto("8.00");
        long unidade = unidadeId();
        postJson("/estoque/movimentos", gerente(), Map.of("unidadeId", unidade, "produtoId", produto,
                "tipo", "ENTRADA", "quantidade", 25, "motivo", "reposição"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.tipo").value("ENTRADA"))
                .andExpect(jsonPath("$.saldoAtual").value(25));
        assertEquals(25, saldo(unidade, produto));
        getAuth("/estoque?unidadeId=" + unidade + "&produtoId=" + produto, gerente())
                .andExpect(status().isOk()).andExpect(jsonPath("$[0].saldo").value(25));
        getAuth("/estoque/movimentos?produtoId=" + produto, gerente()).andExpect(status().isOk())
                .andExpect(jsonPath("$.content[0].tipo").value("ENTRADA"));
    }

    @Test
    @DisplayName("SAIDA/AJUSTE negativo acima do saldo retorna 409 ESTOQUE_INSUFICIENTE")
    void saidaMaiorQueSaldo() throws Exception {
        long produto = criarProduto("8.00");
        long unidade = unidadeId();
        entrada(unidade, produto, 5);
        postJson("/estoque/movimentos", gerente(), Map.of("unidadeId", unidade, "produtoId", produto,
                "tipo", "SAIDA", "quantidade", 6, "motivo", "perda"))
                .andExpect(status().isConflict()).andExpect(jsonPath("$.error").value("ESTOQUE_INSUFICIENTE"));
        postJson("/estoque/movimentos", gerente(), Map.of("unidadeId", unidade, "produtoId", produto,
                "tipo", "AJUSTE", "quantidade", -2, "motivo", "inventário")).andExpect(status().isCreated());
        assertEquals(3, saldo(unidade, produto));
    }

    @Test
    @DisplayName("T08 - requisição sem token retorna 401 no formato de erro padrão")
    void t08_semToken() throws Exception {
        mvc.perform(get("/produtos"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.error").value("NAO_AUTENTICADO"))
                .andExpect(jsonPath("$.message").isNotEmpty())
                .andExpect(jsonPath("$.details").isArray())
                .andExpect(jsonPath("$.timestamp").isNotEmpty())
                .andExpect(jsonPath("$.path").value("/produtos"))
                .andExpect(jsonPath("$.requestId").isNotEmpty());
        mvc.perform(get("/produtos").header("Authorization", "Bearer token.invalido.aqui"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    @DisplayName("T09 - CLIENTE em POST /produtos retorna 403")
    void t09_clienteCriandoProduto() throws Exception {
        postJson("/produtos", cliente(), Map.of("categoriaId", 1, "nome", "Proibido", "preco", 10))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.error").value("ACESSO_NEGADO"))
                .andExpect(jsonPath("$.requestId").isNotEmpty());
        getAuth("/estoque", cliente()).andExpect(status().isForbidden());
    }

    @Test
    @DisplayName("X-Request-Id enviado é propagado no header e no corpo do erro")
    void requestIdPropagado() throws Exception {
        mvc.perform(get("/produtos").header("X-Request-Id", "req-abc-123"))
                .andExpect(status().isUnauthorized())
                .andExpect(header().string("X-Request-Id", "req-abc-123"))
                .andExpect(jsonPath("$.requestId").value("req-abc-123"));
    }

    @Test
    @DisplayName("Rotas não mapeadas são negadas por padrão e health/swagger são públicos")
    void negarPorPadraoERotasPublicas() throws Exception {
        mvc.perform(get("/rota-inexistente")).andExpect(status().isUnauthorized());
        mvc.perform(get("/actuator/health")).andExpect(status().isOk()).andExpect(jsonPath("$.status").value("UP"));
        mvc.perform(get("/v3/api-docs")).andExpect(status().isOk());
    }

    @Test
    @DisplayName("JSON ilegível retorna 400 no formato padrão")
    void jsonIlegivel() throws Exception {
        mvc.perform(post("/auth/login").contentType(MediaType.APPLICATION_JSON).content("{nao é json"))
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.error").value("VALIDACAO"));
    }
}
