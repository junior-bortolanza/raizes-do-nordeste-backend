package br.com.raizesdonordeste.application;

import br.com.raizesdonordeste.api.dto.EstoqueDto;
import br.com.raizesdonordeste.api.dto.PageResponse;
import br.com.raizesdonordeste.domain.entity.Estoque;
import br.com.raizesdonordeste.domain.entity.EstoqueId;
import br.com.raizesdonordeste.domain.entity.MovimentoEstoque;
import br.com.raizesdonordeste.domain.entity.Produto;
import br.com.raizesdonordeste.domain.enums.TipoMovimento;
import br.com.raizesdonordeste.domain.exception.EstoqueInsuficienteException;
import br.com.raizesdonordeste.domain.exception.RecursoNaoEncontradoException;
import br.com.raizesdonordeste.domain.exception.RequisicaoInvalidaException;
import br.com.raizesdonordeste.infrastructure.repository.EstoqueRepository;
import br.com.raizesdonordeste.infrastructure.repository.MovimentoEstoqueRepository;
import br.com.raizesdonordeste.infrastructure.repository.ProdutoRepository;
import br.com.raizesdonordeste.infrastructure.repository.UnidadeRepository;
import java.util.List;
import java.util.UUID;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class EstoqueService {

    private final EstoqueRepository estoques;
    private final MovimentoEstoqueRepository movimentos;
    private final UnidadeRepository unidades;
    private final ProdutoRepository produtos;
    private final AuditoriaService auditoria;

    public EstoqueService(EstoqueRepository estoques, MovimentoEstoqueRepository movimentos,
            UnidadeRepository unidades, ProdutoRepository produtos, AuditoriaService auditoria) {
        this.estoques = estoques;
        this.movimentos = movimentos;
        this.unidades = unidades;
        this.produtos = produtos;
        this.auditoria = auditoria;
    }

    @Transactional(readOnly = true)
    public List<EstoqueDto.SaldoResposta> consultar(Long unidadeId, Long produtoId) {
        Specification<Estoque> spec = Specification.where(null);
        if (unidadeId != null) {
            spec = spec.and((r, q, cb) -> cb.equal(r.get("id").get("unidadeId"), unidadeId));
        }
        if (produtoId != null) {
            spec = spec.and((r, q, cb) -> cb.equal(r.get("id").get("produtoId"), produtoId));
        }
        return estoques.findAll(spec, Sort.by("id.unidadeId", "id.produtoId")).stream()
                .map(e -> EstoqueDto.SaldoResposta.de(e, produtos.findById(e.getId().getProdutoId())
                        .map(Produto::getNome).orElse(null)))
                .toList();
    }

    @Transactional(readOnly = true)
    public PageResponse<EstoqueDto.MovimentoResposta> listarMovimentos(Long unidadeId, Long produtoId, int page,
            int limit) {
        Specification<MovimentoEstoque> spec = Specification.where(null);
        if (unidadeId != null) {
            spec = spec.and((r, q, cb) -> cb.equal(r.get("unidadeId"), unidadeId));
        }
        if (produtoId != null) {
            spec = spec.and((r, q, cb) -> cb.equal(r.get("produtoId"), produtoId));
        }
        var pagina = movimentos.findAll(spec, PageRequest.of(page, limit, Sort.by(Sort.Direction.DESC, "id")))
                .map(m -> EstoqueDto.MovimentoResposta.de(m, null));
        return PageResponse.de(pagina);
    }

    @Transactional
    public EstoqueDto.MovimentoResposta movimentar(EstoqueDto.MovimentoRequest req, UsuarioLogado logado) {
        int variacao = calcularVariacao(req.tipo(), req.quantidade());
        unidades.findById(req.unidadeId())
                .orElseThrow(() -> new RecursoNaoEncontradoException("Unidade não encontrada: " + req.unidadeId()));
        produtos.findById(req.produtoId())
                .orElseThrow(() -> new RecursoNaoEncontradoException("Produto não encontrado: " + req.produtoId()));

        Estoque estoque = aplicarVariacao(req.unidadeId(), req.produtoId(), variacao);
        MovimentoEstoque mov = movimentos.save(new MovimentoEstoque(req.unidadeId(), req.produtoId(), logado.id(),
                null, req.tipo(), req.quantidade(), req.motivo()));
        auditoria.registrar(logado.id(), "ESTOQUE_MOVIMENTO", "estoque", req.unidadeId() + ":" + req.produtoId(),
                req.tipo() + " " + req.quantidade() + " (saldo: " + estoque.getSaldo() + ")");
        return EstoqueDto.MovimentoResposta.de(mov, estoque.getSaldo());
    }

    /** Baixa de estoque para um pedido (usa bloqueio pessimista). */
    public void baixarParaPedido(Long unidadeId, Long produtoId, int quantidade, UUID usuarioId, UUID pedidoId) {
        aplicarVariacao(unidadeId, produtoId, -quantidade);
        movimentos.save(new MovimentoEstoque(unidadeId, produtoId, usuarioId, pedidoId, TipoMovimento.SAIDA,
                quantidade, "Pedido " + pedidoId));
    }

    public void estornarPedido(Long unidadeId, Long produtoId, int quantidade, UUID usuarioId, UUID pedidoId,
            String motivo) {
        aplicarVariacao(unidadeId, produtoId, quantidade);
        movimentos.save(new MovimentoEstoque(unidadeId, produtoId, usuarioId, pedidoId, TipoMovimento.ESTORNO,
                quantidade, motivo));
    }

    private int calcularVariacao(TipoMovimento tipo, int quantidade) {
        return switch (tipo) {
            case ENTRADA -> {
                exigirPositiva(quantidade);
                yield quantidade;
            }
            case SAIDA -> {
                exigirPositiva(quantidade);
                yield -quantidade;
            }
            case AJUSTE -> {
                if (quantidade == 0) {
                    throw new RequisicaoInvalidaException("quantidade", "quantidade do ajuste não pode ser zero");
                }
                yield quantidade;
            }
            case ESTORNO -> throw new RequisicaoInvalidaException("tipo",
                    "ESTORNO é gerado automaticamente pelo sistema");
        };
    }

    private void exigirPositiva(int quantidade) {
        if (quantidade < 1) {
            throw new RequisicaoInvalidaException("quantidade", "quantidade deve ser >= 1");
        }
    }

    private Estoque aplicarVariacao(Long unidadeId, Long produtoId, int variacao) {
        Estoque estoque = estoques.buscarComBloqueio(unidadeId, produtoId).orElse(null);
        if (estoque == null) {
            if (variacao < 0) {
                throw new EstoqueInsuficienteException(
                        "Estoque insuficiente para o produto " + produtoId + " na unidade " + unidadeId);
            }
            estoque = new Estoque(unidadeId, produtoId);
        }
        estoque.aplicar(variacao);
        return estoques.save(estoque);
    }
}
