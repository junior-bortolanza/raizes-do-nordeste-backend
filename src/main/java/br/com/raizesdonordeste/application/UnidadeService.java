package br.com.raizesdonordeste.application;

import br.com.raizesdonordeste.api.dto.UnidadeDto;
import br.com.raizesdonordeste.domain.entity.Estoque;
import br.com.raizesdonordeste.domain.entity.Produto;
import br.com.raizesdonordeste.domain.entity.Unidade;
import br.com.raizesdonordeste.domain.exception.RecursoNaoEncontradoException;
import br.com.raizesdonordeste.infrastructure.repository.EstoqueRepository;
import br.com.raizesdonordeste.infrastructure.repository.ProdutoRepository;
import br.com.raizesdonordeste.infrastructure.repository.UnidadeRepository;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class UnidadeService {

    private final UnidadeRepository unidades;
    private final ProdutoRepository produtos;
    private final EstoqueRepository estoques;
    private final AuditoriaService auditoria;

    public UnidadeService(UnidadeRepository unidades, ProdutoRepository produtos, EstoqueRepository estoques,
            AuditoriaService auditoria) {
        this.unidades = unidades;
        this.produtos = produtos;
        this.estoques = estoques;
        this.auditoria = auditoria;
    }

    @Transactional(readOnly = true)
    public List<UnidadeDto.Resposta> listar() {
        return unidades.findAll(Sort.by("id")).stream().filter(Unidade::isAtiva).map(UnidadeDto.Resposta::de)
                .toList();
    }

    @Transactional
    public UnidadeDto.Resposta criar(UnidadeDto.CriarRequest req, UsuarioLogado logado) {
        Unidade unidade = unidades.save(new Unidade(req.nome().trim(), req.cidade().trim(),
                req.uf().trim().toUpperCase()));
        auditoria.registrar(logado.id(), "UNIDADE_CRIADA", "unidade", unidade.getId().toString(), unidade.getNome());
        return UnidadeDto.Resposta.de(unidade);
    }

    @Transactional(readOnly = true)
    public List<UnidadeDto.CardapioItem> cardapio(Long unidadeId, String categoria) {
        unidades.findById(unidadeId).filter(Unidade::isAtiva)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Unidade não encontrada: " + unidadeId));

        Specification<Produto> spec = (root, query, cb) -> cb.isTrue(root.get("ativo"));
        if (categoria != null && !categoria.isBlank()) {
            String nome = categoria.trim().toLowerCase();
            spec = spec.and((root, query, cb) -> cb.equal(cb.lower(root.get("categoria").get("nome")), nome));
        }
        Map<Long, Integer> saldos = new HashMap<>();
        for (Estoque e : estoques.findByUnidade(unidadeId)) {
            saldos.put(e.getId().getProdutoId(), e.getSaldo());
        }
        return produtos.findAll(spec, Sort.by("nome")).stream()
                .map(p -> new UnidadeDto.CardapioItem(p.getId(), p.getNome(), p.getDescricao(), p.getPreco(),
                        p.getCategoria().getNome(), saldos.getOrDefault(p.getId(), 0) > 0))
                .toList();
    }
}
