package br.com.raizesdonordeste.application;

import br.com.raizesdonordeste.api.dto.PageResponse;
import br.com.raizesdonordeste.api.dto.ProdutoDto;
import br.com.raizesdonordeste.domain.entity.Categoria;
import br.com.raizesdonordeste.domain.entity.Produto;
import br.com.raizesdonordeste.domain.exception.RecursoNaoEncontradoException;
import br.com.raizesdonordeste.infrastructure.repository.CategoriaRepository;
import br.com.raizesdonordeste.infrastructure.repository.ProdutoRepository;
import java.math.BigDecimal;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class ProdutoService {

    private final ProdutoRepository produtos;
    private final CategoriaRepository categorias;
    private final AuditoriaService auditoria;

    public ProdutoService(ProdutoRepository produtos, CategoriaRepository categorias, AuditoriaService auditoria) {
        this.produtos = produtos;
        this.categorias = categorias;
        this.auditoria = auditoria;
    }

    @Transactional(readOnly = true)
    public PageResponse<ProdutoDto.Resposta> listar(int page, int limit, String categoria) {
        Specification<Produto> spec = (root, query, cb) -> cb.isTrue(root.get("ativo"));
        if (categoria != null && !categoria.isBlank()) {
            String nome = categoria.trim().toLowerCase();
            spec = spec.and((root, query, cb) -> cb.equal(cb.lower(root.get("categoria").get("nome")), nome));
        }
        var pagina = produtos.findAll(spec, PageRequest.of(page, limit, Sort.by("nome", "id")))
                .map(ProdutoDto.Resposta::de);
        return PageResponse.de(pagina);
    }

    @Transactional(readOnly = true)
    public ProdutoDto.Resposta buscar(Long id) {
        return ProdutoDto.Resposta.de(buscarEntidade(id));
    }

    @Transactional
    public ProdutoDto.Resposta criar(ProdutoDto.SalvarRequest req, UsuarioLogado logado) {
        Produto produto = produtos.save(new Produto(categoria(req.categoriaId()), req.nome().trim(),
                req.descricao(), req.preco()));
        auditoria.registrar(logado.id(), "PRODUTO_CRIADO", "produto", produto.getId().toString(),
                "preco: " + produto.getPreco());
        return ProdutoDto.Resposta.de(produto);
    }

    @Transactional
    public ProdutoDto.Resposta atualizar(Long id, ProdutoDto.SalvarRequest req, UsuarioLogado logado) {
        Produto produto = buscarEntidade(id);
        BigDecimal precoAnterior = produto.getPreco();
        produto.atualizar(categoria(req.categoriaId()), req.nome().trim(), req.descricao(), req.preco());
        auditoria.registrar(logado.id(), "PRODUTO_ATUALIZADO", "produto", id.toString(), null);
        if (precoAnterior.compareTo(req.preco()) != 0) {
            auditoria.registrar(logado.id(), "PRODUTO_PRECO_ALTERADO", "produto", id.toString(),
                    "preco: " + precoAnterior + " -> " + req.preco());
        }
        return ProdutoDto.Resposta.de(produto);
    }

    @Transactional
    public ProdutoDto.Resposta definirAtivo(Long id, boolean ativo, UsuarioLogado logado) {
        Produto produto = buscarEntidade(id);
        produto.setAtivo(ativo);
        auditoria.registrar(logado.id(), "PRODUTO_ATIVO_ALTERADO", "produto", id.toString(), "ativo: " + ativo);
        return ProdutoDto.Resposta.de(produto);
    }

    private Produto buscarEntidade(Long id) {
        return produtos.findById(id)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Produto não encontrado: " + id));
    }

    private Categoria categoria(Long id) {
        return categorias.findById(id)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Categoria não encontrada: " + id));
    }
}
