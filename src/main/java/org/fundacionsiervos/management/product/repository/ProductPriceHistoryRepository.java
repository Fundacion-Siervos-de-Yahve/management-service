package org.fundacionsiervos.management.product.repository;

import org.fundacionsiervos.management.product.entity.ProductPriceHistory;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface ProductPriceHistoryRepository extends JpaRepository<ProductPriceHistory, Long> {
    boolean existsByProductId(Long id);

    List<ProductPriceHistory> findAllByProductIdOrderByUpdatedAtDescIdDesc(Long productId);
}
