package br.com.raizesdonordeste;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
public abstract class ApiTestBase {

    protected static final String SENHA = "Senha@123";
    private static final Map<String, String> TOKENS = new ConcurrentHashMap<>();

    @Autowired
    protected MockMvc mvc;
    @Autowired
    protected ObjectMapper om;
    @Autowired
    protected JdbcTemplate jdbc;

    protected JsonNode json(MvcResult result) throws Exception {
        return om.readTree(result.getResponse().getContentAsString());
    }

    protected String token(String email) throws Exception {
        String cached = TOKENS.get(email);
        if (cached != null) {
            return cached;
        }
        MvcResult r = mvc.perform(post("/auth/login").contentType(MediaType.APPLICATION_JSON)
                .content(om.writeValueAsString(Map.of("email", email, "senha", SENHA)))).andReturn();
        String token = json(r).get("accessToken").asText();
        TOKENS.put(email, token);
        return token;
    }

    protected String admin() throws Exception {
        return token("admin@raizes.com");
    }

    protected String gerente() throws Exception {
        return token("gerente@raizes.com");
    }

    protected String cozinha() throws Exception {
        return token("cozinha@raizes.com");
    }

    protected String atendente() throws Exception {
        return token("atendente@raizes.com");
    }

    protected String cliente() throws Exception {
        return token("cliente@raizes.com");
    }

    protected MockHttpServletRequestBuilder comToken(MockHttpServletRequestBuilder b, String token) {
        return b.header("Authorization", "Bearer " + token);
    }

    protected ResultActions postJson(String url, String token, Object body) throws Exception {
        MockHttpServletRequestBuilder b = post(url).contentType(MediaType.APPLICATION_JSON)
                .content(body instanceof String s ? s : om.writeValueAsString(body));
        return mvc.perform(token == null ? b : comToken(b, token));
    }

    protected ResultActions getAuth(String url, String token) throws Exception {
        return mvc.perform(comToken(get(url), token));
    }

    protected long unidadeId() {
        return jdbc.queryForObject("select min(id) from unidade", Long.class);
    }

    /** Cria um produto novo (dados isolados por teste) e devolve o id. */
    protected long criarProduto(String preco) throws Exception {
        long categoriaId = jdbc.queryForObject("select min(id) from categoria", Long.class);
        MvcResult r = postJson("/produtos", gerente(), Map.of("categoriaId", categoriaId,
                "nome", "Produto teste " + System.nanoTime(), "descricao", "teste", "preco", new java.math.BigDecimal(preco)))
                .andReturn();
        return json(r).get("id").asLong();
    }

    protected void entrada(long unidadeId, long produtoId, int quantidade) throws Exception {
        postJson("/estoque/movimentos", gerente(), Map.of("unidadeId", unidadeId, "produtoId", produtoId,
                "tipo", "ENTRADA", "quantidade", quantidade, "motivo", "carga de teste")).andReturn();
    }

    protected long produtoComEstoque(String preco, int saldo) throws Exception {
        long produto = criarProduto(preco);
        entrada(unidadeId(), produto, saldo);
        return produto;
    }

    protected int saldo(long unidadeId, long produtoId) {
        Integer saldo = jdbc.query("select saldo from estoque where unidade_id = ? and produto_id = ?",
                rs -> rs.next() ? rs.getInt(1) : null, unidadeId, produtoId);
        return saldo == null ? 0 : saldo;
    }

    protected Map<String, Object> pedido(String canal, long produtoId, int quantidade, String simular) {
        Map<String, Object> m = new java.util.LinkedHashMap<>();
        if (canal != null) {
            m.put("canalPedido", canal);
        }
        m.put("unidadeId", unidadeId());
        m.put("itens", java.util.List.of(Map.of("produtoId", produtoId, "quantidade", quantidade)));
        m.put("formaPagamento", "MOCK");
        if (simular != null) {
            m.put("simularPagamento", simular);
        }
        return m;
    }

    protected String criarPedidoAprovado(String token, long produtoId, int quantidade) throws Exception {
        MvcResult r = postJson("/pedidos", token, pedido("APP", produtoId, quantidade, null)).andReturn();
        return json(r).get("id").asText();
    }

    protected int contarAuditoria(String acao, String entidadeId) {
        return jdbc.queryForObject("select count(*) from log_auditoria where acao = ? and entidade_id = ?",
                Integer.class, acao, entidadeId);
    }
}
