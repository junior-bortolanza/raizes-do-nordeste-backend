package br.com.raizesdonordeste.infrastructure.repository;

import br.com.raizesdonordeste.domain.entity.Estoque;
import br.com.raizesdonordeste.domain.entity.EstoqueId;
import jakarta.persistence.LockModeType;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface EstoqueRepository extends JpaRepository<Estoque, EstoqueId>, JpaSpecificationExecutor<Estoque> {

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select e from Estoque e where e.id.unidadeId = :unidadeId and e.id.produtoId = :produtoId")
    Optional<Estoque> buscarComBloqueio(@Param("unidadeId") Long unidadeId, @Param("produtoId") Long produtoId);

    @Query("select e from Estoque e where e.id.unidadeId = :unidadeId")
    List<Estoque> findByUnidade(@Param("unidadeId") Long unidadeId);
}
