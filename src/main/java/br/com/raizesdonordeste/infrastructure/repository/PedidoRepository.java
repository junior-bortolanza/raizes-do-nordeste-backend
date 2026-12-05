package br.com.raizesdonordeste.infrastructure.repository;

import br.com.raizesdonordeste.domain.entity.Pedido;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

public interface PedidoRepository extends JpaRepository<Pedido, UUID>, JpaSpecificationExecutor<Pedido> {

    Optional<Pedido> findByIdempotencyKey(String idempotencyKey);
}
