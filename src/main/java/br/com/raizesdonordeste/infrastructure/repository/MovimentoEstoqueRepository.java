package br.com.raizesdonordeste.infrastructure.repository;

import br.com.raizesdonordeste.domain.entity.MovimentoEstoque;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

public interface MovimentoEstoqueRepository
        extends JpaRepository<MovimentoEstoque, Long>, JpaSpecificationExecutor<MovimentoEstoque> {
}
