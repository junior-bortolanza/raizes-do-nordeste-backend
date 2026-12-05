package br.com.raizesdonordeste.application;

import br.com.raizesdonordeste.api.dto.PageResponse;
import br.com.raizesdonordeste.api.dto.PagamentoDto;
import br.com.raizesdonordeste.api.dto.PedidoDto;
import br.com.raizesdonordeste.domain.entity.ItemPedido;
import br.com.raizesdonordeste.domain.entity.Pagamento;
import br.com.raizesdonordeste.domain.entity.Pedido;
import br.com.raizesdonordeste.domain.entity.PedidoStatusHistorico;
import br.com.raizesdonordeste.domain.entity.Produto;
import br.com.raizesdonordeste.domain.entity.Unidade;
import br.com.raizesdonordeste.domain.enums.CanalPedido;
import br.com.raizesdonordeste.domain.enums.Perfil;
import br.com.raizesdonordeste.domain.enums.StatusPagamento;
import br.com.raizesdonordeste.domain.enums.StatusPedido;
import br.com.raizesdonordeste.domain.exception.AcessoNegadoException;
import br.com.raizesdonordeste.domain.exception.ConflitoException;
import br.com.raizesdonordeste.domain.exception.RecursoNaoEncontradoException;
import br.com.raizesdonordeste.domain.exception.RequisicaoInvalidaException;
import br.com.raizesdonordeste.domain.exception.TransicaoInvalidaException;
import br.com.raizesdonordeste.infrastructure.repository.PagamentoRepository;
import br.com.raizesdonordeste.infrastructure.repository.PedidoRepository;
import br.com.raizesdonordeste.infrastructure.repository.PedidoStatusHistoricoRepository;
import br.com.raizesdonordeste.infrastructure.repository.ProdutoRepository;
import br.com.raizesdonordeste.infrastructure.repository.UnidadeRepository;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.UUID;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class PedidoService {

    public record Resultado(PedidoDto.Resposta pedido, boolean reaproveitado) {
    }

    private final PedidoRepository pedidos;
    private final PedidoStatusHistoricoRepository historicos;
    private final PagamentoRepository pagamentos;
    private final UnidadeRepository unidades;
    private final ProdutoRepository produtos;
    private final EstoqueService estoque;
    private final PagamentoService pagamentoService;
    private final AuditoriaService auditoria;
    private final ObjectMapper objectMapper;

    public PedidoService(PedidoRepository pedidos, PedidoStatusHistoricoRepository historicos,
            PagamentoRepository pagamentos, UnidadeRepository unidades, ProdutoRepository produtos,
            EstoqueService estoque, PagamentoService pagamentoService, AuditoriaService auditoria,
            ObjectMapper objectMapper) {
        this.pedidos = pedidos;
        this.historicos = historicos;
        this.pagamentos = pagamentos;
        this.unidades = unidades;
        this.produtos = produtos;
        this.estoque = estoque;
        this.pagamentoService = pagamentoService;
        this.auditoria = auditoria;
        this.objectMapper = objectMapper;
    }

    /** Fluxo A completo em uma única transação: valida, baixa estoque, cobra (mock) e define o status. */
    @Transactional
    public Resultado criar(PedidoDto.CriarRequest req, String idempotencyKey, UsuarioLogado logado) {
        String chave = idempotencyKey == null || idempotencyKey.isBlank() ? null : idempotencyKey.trim();
        if (chave != null && chave.length() > 80) {
            throw new RequisicaoInvalidaException("Idempotency-Key", "Idempotency-Key deve ter no máximo 80 caracteres");
        }
        if (chave != null) {
            Pedido existente = pedidos.findByIdempotencyKey(chave).orElse(null);
            if (existente != null) {
                if (!existente.getUsuarioId().equals(logado.id())) {
                    throw new ConflitoException("IDEMPOTENCY_KEY_EM_USO", "Idempotency-Key já utilizada");
                }
                return new Resultado(paraResposta(existente), true);
            }
        }

        unidades.findById(req.unidadeId()).filter(Unidade::isAtiva)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Unidade não encontrada: " + req.unidadeId()));

        // Consolida itens repetidos e ordena por produto (ordem estável de bloqueio evita deadlock).
        Map<Long, Integer> quantidades = new TreeMap<>();
        req.itens().forEach(i -> quantidades.merge(i.produtoId(), i.quantidade(), Integer::sum));

        Pedido pedido = new Pedido(logado.id(), req.unidadeId(), req.canalPedido(), chave);
        BigDecimal subtotal = BigDecimal.ZERO;
        for (Map.Entry<Long, Integer> item : quantidades.entrySet()) {
            Produto produto = produtos.findById(item.getKey()).filter(Produto::isAtivo)
                    .orElseThrow(() -> new RecursoNaoEncontradoException("Produto não encontrado: " + item.getKey()));
            pedido.adicionarItem(new ItemPedido(produto.getId(), item.getValue(), produto.getPreco()));
            subtotal = subtotal.add(produto.getPreco().multiply(BigDecimal.valueOf(item.getValue())));
        }
        pedido.definirValores(subtotal, BigDecimal.ZERO, BigDecimal.ZERO);
        pedido = pedidos.saveAndFlush(pedido);
        registrarHistorico(pedido, null, StatusPedido.CRIADO, logado.id());

        for (Map.Entry<Long, Integer> item : quantidades.entrySet()) {
            estoque.baixarParaPedido(pedido.getUnidadeId(), item.getKey(), item.getValue(), logado.id(),
                    pedido.getId());
        }

        mudarStatus(pedido, StatusPedido.AGUARDANDO_PAGAMENTO, logado.id());
        cobrar(pedido, req.formaPagamento(), req.simularPagamento(), logado.id());

        auditoria.registrar(logado.id(), "PEDIDO_CRIADO", "pedido", pedido.getId().toString(),
                "canal: " + pedido.getCanalPedido() + ", total: " + pedido.getTotal() + ", status: "
                        + pedido.getStatus());
        return new Resultado(paraResposta(pedido), false);
    }

    @Transactional
    public PedidoDto.Resposta retentarPagamento(PagamentoDto.NovoPagamentoRequest req, UsuarioLogado logado) {
        Pedido pedido = buscarComAcesso(req.pedidoId(), logado);
        if (pedido.getStatus() != StatusPedido.AGUARDANDO_PAGAMENTO) {
            throw new TransicaoInvalidaException(
                    "Pedido em status " + pedido.getStatus() + " não aceita novo pagamento");
        }
        cobrar(pedido, req.metodo(), req.simularPagamento(), logado.id());
        return paraResposta(pedido);
    }

    @Transactional(readOnly = true)
    public PageResponse<PedidoDto.Resposta> listar(CanalPedido canal, StatusPedido status, LocalDate de,
            LocalDate ate, int page, int limit, UsuarioLogado logado) {
        Specification<Pedido> spec = Specification.where(null);
        if (logado.perfil() == Perfil.CLIENTE) {
            spec = spec.and((r, q, cb) -> cb.equal(r.get("usuarioId"), logado.id()));
        }
        if (canal != null) {
            spec = spec.and((r, q, cb) -> cb.equal(r.get("canalPedido"), canal));
        }
        if (status != null) {
            spec = spec.and((r, q, cb) -> cb.equal(r.get("status"), status));
        }
        if (de != null) {
            spec = spec.and((r, q, cb) -> cb.greaterThanOrEqualTo(r.get("criadoEm"), de.atStartOfDay()));
        }
        if (ate != null) {
            spec = spec.and((r, q, cb) -> cb.lessThan(r.get("criadoEm"), ate.plusDays(1).atStartOfDay()));
        }
        var pagina = pedidos.findAll(spec, PageRequest.of(page, limit, Sort.by(Sort.Direction.DESC, "criadoEm")))
                .map(this::paraResposta);
        return PageResponse.de(pagina);
    }

    @Transactional(readOnly = true)
    public PedidoDto.Resposta buscar(UUID id, UsuarioLogado logado) {
        return paraResposta(buscarComAcesso(id, logado));
    }

    @Transactional
    public PedidoDto.Resposta atualizarStatus(UUID id, StatusPedido novo, UsuarioLogado logado) {
        Pedido pedido = pedidos.findById(id).orElseThrow(() -> naoEncontrado(id));
        StatusPedido anterior = pedido.getStatus();
        if (!anterior.permiteAvancarPara(novo)) {
            throw new TransicaoInvalidaException("Transição de " + anterior + " para " + novo + " não é permitida");
        }
        Perfil perfil = logado.perfil();
        boolean permitido = perfil.isGestao()
                || (novo == StatusPedido.PRONTO && perfil == Perfil.COZINHA)
                || (novo == StatusPedido.ENTREGUE && perfil == Perfil.ATENDENTE);
        if (!permitido) {
            throw new AcessoNegadoException("Perfil " + perfil + " não pode mover o pedido para " + novo);
        }
        mudarStatus(pedido, novo, logado.id());
        auditoria.registrar(logado.id(), "PEDIDO_STATUS_ALTERADO", "pedido", id.toString(), anterior + " -> " + novo);
        return paraResposta(pedido);
    }

    @Transactional
    public PedidoDto.Resposta cancelar(UUID id, String motivo, UsuarioLogado logado) {
        Pedido pedido = pedidos.findById(id).orElseThrow(() -> naoEncontrado(id));
        Perfil perfil = logado.perfil();
        if (perfil == Perfil.COZINHA) {
            throw new AcessoNegadoException("Perfil COZINHA não pode cancelar pedidos");
        }
        boolean cliente = perfil == Perfil.CLIENTE;
        if (cliente && !pedido.getUsuarioId().equals(logado.id())) {
            throw new AcessoNegadoException("Pedido pertence a outro usuário");
        }
        StatusPedido atual = pedido.getStatus();
        if (!atual.permiteCancelamento()) {
            throw new TransicaoInvalidaException("Pedido em status " + atual + " não pode ser cancelado");
        }
        if (cliente && !atual.antesDoPreparo()) {
            throw new TransicaoInvalidaException("Cliente só pode cancelar antes do início do preparo");
        }
        cancelarEEstornar(pedido, motivo, logado.id());
        auditoria.registrar(logado.id(), "CANCELAMENTO", "pedido", id.toString(), "motivo: " + motivo);
        return paraResposta(pedido);
    }

    @Transactional(readOnly = true)
    public List<PedidoDto.HistoricoResposta> historico(UUID id) {
        if (!pedidos.existsById(id)) {
            throw naoEncontrado(id);
        }
        return historicos.findByPedidoIdOrderByIdAsc(id).stream()
                .map(h -> new PedidoDto.HistoricoResposta(h.getId(), h.getStatusAnterior(), h.getStatusNovo(),
                        h.getUsuarioId(), h.getCriadoEm()))
                .toList();
    }

    @Transactional(readOnly = true)
    public PagamentoDto.Resposta consultarPagamento(UUID pedidoId, UsuarioLogado logado) {
        buscarComAcesso(pedidoId, logado);
        return pagamentos.findFirstByPedidoIdOrderByCriadoEmDesc(pedidoId).map(PagamentoDto.Resposta::de)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Pagamento não encontrado para o pedido " + pedidoId));
    }

    private void cobrar(Pedido pedido, String metodo, String simulacao, UUID usuarioId) {
        Pagamento pagamento = pagamentoService.cobrar(pedido.getId(), pedido.getTotal(), metodo, simulacao);
        if (pagamento.getStatus() == StatusPagamento.APROVADO) {
            mudarStatus(pedido, StatusPedido.EM_PREPARO, usuarioId);
        } else if (pagamento.getStatus() == StatusPagamento.RECUSADO) {
            cancelarEEstornar(pedido, "Pagamento recusado", usuarioId);
        }
        auditoria.registrar(usuarioId, "PAGAMENTO_PROCESSADO", "pagamento", pagamento.getId().toString(),
                "pedido: " + pedido.getId() + ", status: " + pagamento.getStatus());
    }

    private void cancelarEEstornar(Pedido pedido, String motivo, UUID usuarioId) {
        StatusPedido anterior = pedido.getStatus();
        pedido.cancelar(motivo);
        registrarHistorico(pedido, anterior, StatusPedido.CANCELADO, usuarioId);
        for (ItemPedido item : new ArrayList<>(pedido.getItens())) {
            estoque.estornarPedido(pedido.getUnidadeId(), item.getProdutoId(), item.getQuantidade(), usuarioId,
                    pedido.getId(), motivo);
        }
    }

    private void mudarStatus(Pedido pedido, StatusPedido novo, UUID usuarioId) {
        StatusPedido anterior = pedido.getStatus();
        pedido.setStatus(novo);
        registrarHistorico(pedido, anterior, novo, usuarioId);
    }

    private void registrarHistorico(Pedido pedido, StatusPedido anterior, StatusPedido novo, UUID usuarioId) {
        historicos.save(new PedidoStatusHistorico(pedido.getId(), usuarioId, anterior, novo));
    }

    private Pedido buscarComAcesso(UUID id, UsuarioLogado logado) {
        Pedido pedido = pedidos.findById(id).orElseThrow(() -> naoEncontrado(id));
        if (logado.perfil() == Perfil.CLIENTE && !pedido.getUsuarioId().equals(logado.id())) {
            throw new AcessoNegadoException("Pedido pertence a outro usuário");
        }
        return pedido;
    }

    private RecursoNaoEncontradoException naoEncontrado(UUID id) {
        return new RecursoNaoEncontradoException("Pedido não encontrado: " + id);
    }

    private PedidoDto.Resposta paraResposta(Pedido p) {
        List<PedidoDto.ItemResposta> itens = p.getItens().stream()
                .map(i -> new PedidoDto.ItemResposta(i.getProdutoId(), i.getQuantidade(), i.getPrecoUnitario()))
                .toList();
        PagamentoDto.Resumo resumo = pagamentos.findFirstByPedidoIdOrderByCriadoEmDesc(p.getId())
                .map(pg -> new PagamentoDto.Resumo(pg.getTransacaoIdExterno(), pg.getStatus(),
                        extrairMensagem(pg.getPayloadRecebido())))
                .orElse(null);
        return new PedidoDto.Resposta(p.getId(), p.getUsuarioId(), p.getCanalPedido(), p.getUnidadeId(),
                p.getStatus(), p.getSubtotal(), p.getDescontoCampanha(), p.getDescontoPontos(), p.getTotal(),
                p.getMotivoCancelamento(), itens, resumo, p.getCriadoEm());
    }

    private String extrairMensagem(String payload) {
        try {
            JsonNode no = objectMapper.readTree(payload);
            return no.path("mensagem").asText(null);
        } catch (Exception e) {
            return null;
        }
    }
}
