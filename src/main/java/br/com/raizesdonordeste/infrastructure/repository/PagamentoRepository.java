package br.com.raizesdonordeste.infrastructure.repository;

import br.com.raizesdonordeste.domain.entity.Pagamento;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface PagamentoRepository extends JpaRepository<Pagamento, UUID> {

    Optional<Pagamento> findFirstByPedidoIdOrderByCriadoEmDesc(UUID pedidoId);
}
