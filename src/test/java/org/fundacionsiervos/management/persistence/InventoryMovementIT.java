package org.fundacionsiervos.management.persistence;

import org.fundacionsiervos.management.inventory.entity.InventoryMovement;
import org.fundacionsiervos.management.inventory.entity.MovementDirection;
import org.fundacionsiervos.management.inventory.entity.MovementReason;
import org.fundacionsiervos.management.inventory.repository.InventoryMovementRepository;
import org.fundacionsiervos.management.product.entity.AcquisitionType;
import org.fundacionsiervos.management.product.entity.Product;
import org.fundacionsiervos.management.support.AbstractIntegrationTest;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.dao.DataIntegrityViolationException;

import java.math.BigDecimal;
import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.*;

class InventoryMovementIT extends AbstractIntegrationTest {

    @Autowired
    InventoryMovementRepository movements;

    private Product product() {
        return saveProduct(link(saveSupplier("PR01"), saveCategory("01")), "01", null, AcquisitionType.GYE_CONSIGNACION);
    }

    private InventoryMovement.InventoryMovementBuilder base(Product p, int qty) {
        return InventoryMovement.builder().product(p).direction(MovementDirection.IN)
                .reason(MovementReason.PURCHASE).quantity(qty).movementDate(LocalDate.of(2026, 8, 10));
    }

    @Test
    @DisplayName("persists a movement and snapshots the product acquisition type")
    void persists() {
        Product p = product();
        InventoryMovement saved = movements.save(base(p, 5).unitCost(new BigDecimal("10.00")).reference("Entrega").build());

        InventoryMovement found = movements.findById(saved.getId()).orElseThrow();
        assertEquals(5, found.getQuantity());
        assertEquals(AcquisitionType.GYE_CONSIGNACION, found.getAcquisitionType());
        assertEquals("Entrega", found.getReference());
    }

    @Test
    @DisplayName("quantity must be greater than zero (DB check)")
    void quantityPositive() {
        Product p = product();
        assertThrows(DataIntegrityViolationException.class, () -> movements.saveAndFlush(base(p, 0).build()));
    }

    @Test
    @DisplayName("negative unit cost is rejected")
    void negativeCost() {
        Product p = product();
        assertThrows(DataIntegrityViolationException.class,
                () -> movements.saveAndFlush(base(p, 1).unitCost(new BigDecimal("-1")).build()));
    }

    @Test
    @DisplayName("a product with movements cannot be deleted")
    void productProtected() {
        Product p = product();
        movements.saveAndFlush(base(p, 1).build());
        assertThrows(DataIntegrityViolationException.class, () -> productRepository.delete(p));
        productRepository.flush();
    }

    @Test
    @DisplayName("related movement links a repair to its entry; listing is ordered by date then id")
    void relatedAndOrdering() {
        Product p = product();
        InventoryMovement in = movements.save(base(p, 10).build());
        InventoryMovement out = movements.save(InventoryMovement.builder().product(p)
                .direction(MovementDirection.OUT).reason(MovementReason.REPAIR).quantity(2)
                .movementDate(LocalDate.of(2026, 8, 5)).relatedMovement(in).build());

        var list = movements.findAllByProductIdOrderByMovementDateAscIdAsc(p.getId());
        assertEquals(out.getId(), list.get(0).getId());
        assertEquals(in.getId(), list.get(0).getRelatedMovement().getId());
    }
}
