package org.fundacionsiervos.management.inventory.repository;

import org.fundacionsiervos.management.inventory.entity.InventoryMovement;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface InventoryMovementRepository extends JpaRepository<InventoryMovement, Long> {
    List<InventoryMovement> findAllByProductIdOrderByMovementDateAscIdAsc(Long productId);
}
