package org.fundacionsiervos.management.inventory.repository;

import org.fundacionsiervos.management.inventory.entity.InventoryClosing;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface InventoryClosingRepository extends JpaRepository<InventoryClosing, Long> {
    boolean existsByPeriod(String period);

    Optional<InventoryClosing> findFirstByOrderByClosingDateDesc();

    List<InventoryClosing> findAllByOrderByClosingDateDesc();
}
