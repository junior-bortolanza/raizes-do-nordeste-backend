package br.com.raizesdonordeste;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.databind.JsonNode;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.ResultActions;

class PedidoTests extends ApiTestBase {

    private ResultActions mudarStatus(String id, String token, String status) throws Exception {
        return mvc.perform(comToken(patch("/pedidos/" + id + "/status").contentType(MediaType.APPLICATION_JSON)
                .content("{\"status\":\"" + status + "\"}"), token));
    }

    @Test
    @DisplayName("T05 - criar pedido com pagamento aprovado retorna 201, EM_PREPARO e estoque baixado")
    void t05_pedidoAprovado() throws Exception {
        long produto = produtoComEstoque("20.00", 10);
        long unidade = unidadeId();
        postJson("/pedidos", cliente(), pedido("APP", produto, 3, null))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value("EM_PREPARO"))
                .andExpect(jsonPath("$.canalPedido").value("APP"))
                .andExpect(jsonPath("$.subtotal").value(60.00))
                .andExpect(jsonPath("$.descontoCampanha").value(0))
                .andExpect(jsonPath("$.descontoPontos").value(0))
                .andExpect(jsonPath("$.total").value(60.00))
                .andExpect(jsonPath("$.itens.length()").value(1))
                .andExpect(jsonPath("$.pagamento.status").value("APROVADO"))
                .andExpect(jsonPath("$.pagamento.transacaoId").value(org.hamcrest.Matchers.startsWith("mock-")))
                .andExpect(jsonPath("$.pagamento.mensagem").isNotEmpty());
        assertEquals(7, saldo(unidade, produto));
    }

    @Test
    @DisplayName("Totais enviados pelo cliente são ignorados (servidor recalcula)")
    void ignoraTotaisDoCliente() throws Exception {
        long produto = produtoComEstoque("10.00", 5);
        Map<String, Object> corpo = new java.util.LinkedHashMap<>(pedido("WEB", produto, 2, null));
        corpo.put("total", 0.01);
        corpo.put("subtotal", 0.01);
        postJson("/pedidos", cliente(), corpo).andExpect(status().isCreated())
                .andExpect(jsonPath("$.total").value(20.00));
    }

    @Test
    @DisplayName("T06 - COZINHA atualiza status para PRONTO (200); ATENDENTE entrega; histórico registrado")
    void t06_statusPronto() throws Exception {
        long produto = produtoComEstoque("12.00", 5);
        String id = criarPedidoAprovado(cliente(), produto, 1);

        mudarStatus(id, atendente(), "PRONTO").andExpect(status().isForbidden());
        mudarStatus(id, cozinha(), "PRONTO").andExpect(status().isOk()).andExpect(jsonPath("$.status").value("PRONTO"));
        mudarStatus(id, cozinha(), "ENTREGUE").andExpect(status().isForbidden());
        mudarStatus(id, atendente(), "ENTREGUE").andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("ENTREGUE"));

        MvcResult h = getAuth("/pedidos/" + id + "/historico", atendente()).andExpect(status().isOk()).andReturn();
        List<String> novos = new java.util.ArrayList<>();
        json(h).forEach(n -> novos.add(n.get("statusNovo").asText()));
        assertEquals(List.of("CRIADO", "AGUARDANDO_PAGAMENTO", "EM_PREPARO", "PRONTO", "ENTREGUE"), novos);
        getAuth("/pedidos/" + id + "/historico", cliente()).andExpect(status().isForbidden());
    }

    @Test
    @DisplayName("Transição inválida retorna 409 TRANSICAO_INVALIDA")
    void transicaoInvalida() throws Exception {
        long produto = produtoComEstoque("12.00", 5);
        String id = criarPedidoAprovado(cliente(), produto, 1);
        mudarStatus(id, atendente(), "ENTREGUE").andExpect(status().isConflict())
                .andExpect(jsonPath("$.error").value("TRANSICAO_INVALIDA"));
        mudarStatus(id, gerente(), "CRIADO").andExpect(status().isConflict())
                .andExpect(jsonPath("$.error").value("TRANSICAO_INVALIDA"));
        mudarStatus(id, cliente(), "PRONTO").andExpect(status().isForbidden());
    }

    @Test
    @DisplayName("T07 - filtro por canalPedido na listagem")
    void t07_filtroCanalPedido() throws Exception {
        long produto = produtoComEstoque("9.00", 10);
        String idApp = json(postJson("/pedidos", cliente(), pedido("APP", produto, 1, null)).andReturn()).get("id")
                .asText();
        String idTotem = json(postJson("/pedidos", cliente(), pedido("TOTEM", produto, 1, null)).andReturn())
                .get("id").asText();

        MvcResult r = getAuth("/pedidos?canalPedido=TOTEM&limit=100", cliente()).andExpect(status().isOk())
                .andReturn();
        boolean achouTotem = false;
        for (JsonNode p : json(r).get("content")) {
            assertEquals("TOTEM", p.get("canalPedido").asText());
            achouTotem |= p.get("id").asText().equals(idTotem);
            assertTrue(!p.get("id").asText().equals(idApp));
        }
        assertTrue(achouTotem);
        getAuth("/pedidos?canalPedido=INVALIDO", cliente()).andExpect(status().isBadRequest());
        getAuth("/pedidos?status=EM_PREPARO&de=2000-01-01&ate=2999-12-31", atendente()).andExpect(status().isOk());
    }

    @Test
    @DisplayName("T10 - estoque insuficiente retorna 409 e nada é persistido")
    void t10_estoqueInsuficiente() throws Exception {
        long produto = produtoComEstoque("15.00", 2);
        long unidade = unidadeId();
        int pedidosAntes = jdbc.queryForObject("select count(*) from pedido", Integer.class);
        postJson("/pedidos", cliente(), pedido("APP", produto, 3, null))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.error").value("ESTOQUE_INSUFICIENTE"));
        assertEquals(2, saldo(unidade, produto));
        assertEquals(pedidosAntes, jdbc.queryForObject("select count(*) from pedido", Integer.class));
    }

    @Test
    @DisplayName("T11 - pedido sem canalPedido retorna 400")
    void t11_semCanalPedido() throws Exception {
        long produto = produtoComEstoque("15.00", 2);
        postJson("/pedidos", cliente(), pedido(null, produto, 1, null))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").value("VALIDACAO"))
                .andExpect(jsonPath("$.details[0].field").value("canalPedido"));
        postJson("/pedidos", cliente(), pedido("XYZ", produto, 1, null))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.details[0].field").value("canalPedido"));
        assertEquals(2, saldo(unidadeId(), produto));
    }

    @Test
    @DisplayName("T12 - quantidade negativa retorna 400")
    void t12_quantidadeNegativa() throws Exception {
        long produto = produtoComEstoque("15.00", 2);
        postJson("/pedidos", cliente(), pedido("APP", produto, -1, null))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.details[0].field").value("itens[0].quantidade"));
    }

    @Test
    @DisplayName("T13 - produto inexistente retorna 404")
    void t13_produtoInexistente() throws Exception {
        postJson("/pedidos", cliente(), pedido("APP", 99999999L, 1, null))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.error").value("RECURSO_NAO_ENCONTRADO"));
        getAuth("/produtos/99999999", cliente()).andExpect(status().isNotFound());
    }

    @Test
    @DisplayName("T14 - pagamento recusado cancela o pedido e estorna o estoque")
    void t14_pagamentoRecusado() throws Exception {
        long produto = produtoComEstoque("30.00", 5);
        long unidade = unidadeId();
        MvcResult r = postJson("/pedidos", cliente(), pedido("APP", produto, 2, "RECUSADO"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value("CANCELADO"))
                .andExpect(jsonPath("$.motivoCancelamento").value("Pagamento recusado"))
                .andExpect(jsonPath("$.pagamento.status").value("RECUSADO"))
                .andReturn();
        String id = json(r).get("id").asText();
        assertEquals(5, saldo(unidade, produto));
        int estornos = jdbc.queryForObject(
                "select count(*) from movimento_estoque where pedido_id = ? and tipo = 'ESTORNO'", Integer.class,
                java.util.UUID.fromString(id));
        assertEquals(1, estornos);
    }

    @Test
    @DisplayName("Pagamento PENDENTE retorna 202, mantém AGUARDANDO_PAGAMENTO e permite nova tentativa")
    void pagamentoPendenteERetentativa() throws Exception {
        long produto = produtoComEstoque("30.00", 5);
        long unidade = unidadeId();
        MvcResult r = postJson("/pedidos", cliente(), pedido("PICKUP", produto, 1, "PENDENTE"))
                .andExpect(status().isAccepted())
                .andExpect(jsonPath("$.status").value("AGUARDANDO_PAGAMENTO"))
                .andExpect(jsonPath("$.pagamento.status").value("PENDENTE"))
                .andReturn();
        String id = json(r).get("id").asText();
        assertEquals(4, saldo(unidade, produto));

        postJson("/pagamentos", cliente(), Map.of("pedidoId", id, "metodo", "PIX"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value("EM_PREPARO"))
                .andExpect(jsonPath("$.pagamento.status").value("APROVADO"));
        getAuth("/pedidos/" + id + "/pagamento", cliente()).andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("APROVADO"))
                .andExpect(jsonPath("$.pedidoId").value(id))
                .andExpect(jsonPath("$.metodo").value("PIX"));
        postJson("/pagamentos", cliente(), Map.of("pedidoId", id, "metodo", "PIX"))
                .andExpect(status().isConflict()).andExpect(jsonPath("$.error").value("TRANSICAO_INVALIDA"));
    }

    @Test
    @DisplayName("T15 - ações sensíveis geram registros em log_auditoria")
    void t15_auditoria() throws Exception {
        long produto = produtoComEstoque("11.00", 5);
        String id = criarPedidoAprovado(cliente(), produto, 1);
        assertEquals(1, contarAuditoria("PEDIDO_CRIADO", id));

        mvc.perform(comToken(org.springframework.test.web.servlet.request.MockMvcRequestBuilders
                .put("/produtos/" + produto).contentType(MediaType.APPLICATION_JSON)
                .content("{\"categoriaId\":" + jdbc.queryForObject("select min(id) from categoria", Long.class)
                        + ",\"nome\":\"Produto reajustado\",\"preco\":13.50}"), gerente()))
                .andExpect(status().isOk()).andExpect(jsonPath("$.preco").value(13.50));
        assertEquals(1, contarAuditoria("PRODUTO_PRECO_ALTERADO", String.valueOf(produto)));

        postJson("/pedidos/" + id + "/cancelamento", atendente(), Map.of("motivo", "Cliente desistiu"))
                .andExpect(status().isOk());
        assertEquals(1, contarAuditoria("CANCELAMENTO", id));

        Integer comRequestId = jdbc.queryForObject(
                "select count(*) from log_auditoria where acao = 'LOGIN' and request_id is not null", Integer.class);
        assertTrue(comRequestId > 0);
    }

    @Test
    @DisplayName("Cancelamento: estorna estoque; CLIENTE só antes do preparo; COZINHA não cancela")
    void cancelamento() throws Exception {
        long produto = produtoComEstoque("11.00", 5);
        long unidade = unidadeId();
        String id = criarPedidoAprovado(cliente(), produto, 2);
        assertEquals(3, saldo(unidade, produto));

        postJson("/pedidos/" + id + "/cancelamento", cliente(), Map.of("motivo", "x"))
                .andExpect(status().isConflict());
        postJson("/pedidos/" + id + "/cancelamento", cozinha(), Map.of("motivo", "x"))
                .andExpect(status().isForbidden());
        postJson("/pedidos/" + id + "/cancelamento", atendente(), Map.of())
                .andExpect(status().isBadRequest());
        postJson("/pedidos/" + id + "/cancelamento", atendente(), Map.of("motivo", "Erro no pedido"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.status").value("CANCELADO"));
        assertEquals(5, saldo(unidade, produto));
        postJson("/pedidos/" + id + "/cancelamento", atendente(), Map.of("motivo", "de novo"))
                .andExpect(status().isConflict());

        // cliente cancela pedido antes do preparo (pagamento pendente)
        String pendente = json(postJson("/pedidos", cliente(), pedido("APP", produto, 1, "PENDENTE")).andReturn())
                .get("id").asText();
        postJson("/pedidos/" + pendente + "/cancelamento", cliente(), Map.of("motivo", "Desisti"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.status").value("CANCELADO"));
        assertEquals(5, saldo(unidade, produto));
    }

    @Test
    @DisplayName("Idempotência: mesma Idempotency-Key não duplica pedido nem baixa estoque")
    void idempotencia() throws Exception {
        long produto = produtoComEstoque("18.00", 10);
        long unidade = unidadeId();
        String chave = "chave-" + System.nanoTime();
        Map<String, Object> corpo = pedido("APP", produto, 2, null);

        MvcResult primeiro = mvc.perform(comToken(post("/pedidos").header("Idempotency-Key", chave)
                .contentType(MediaType.APPLICATION_JSON).content(om.writeValueAsString(corpo)), cliente()))
                .andExpect(status().isCreated()).andReturn();
        MvcResult segundo = mvc.perform(comToken(post("/pedidos").header("Idempotency-Key", chave)
                .contentType(MediaType.APPLICATION_JSON).content(om.writeValueAsString(corpo)), cliente()))
                .andExpect(status().isOk()).andReturn();

        assertEquals(json(primeiro).get("id").asText(), json(segundo).get("id").asText());
        assertEquals(8, saldo(unidade, produto));
        assertEquals(1, jdbc.queryForObject("select count(*) from pedido where idempotency_key = ?", Integer.class,
                chave));
    }

    @Test
    @DisplayName("Visibilidade: CLIENTE não acessa pedido de outro; equipe acessa")
    void visibilidade() throws Exception {
        long produto = produtoComEstoque("18.00", 10);
        String id = criarPedidoAprovado(atendente(), produto, 1);
        getAuth("/pedidos/" + id, cliente()).andExpect(status().isForbidden());
        getAuth("/pedidos/" + id, gerente()).andExpect(status().isOk());
        getAuth("/pedidos/" + id + "/pagamento", cliente()).andExpect(status().isForbidden());
        getAuth("/pedidos/" + java.util.UUID.randomUUID(), cliente()).andExpect(status().isNotFound());
    }
}
