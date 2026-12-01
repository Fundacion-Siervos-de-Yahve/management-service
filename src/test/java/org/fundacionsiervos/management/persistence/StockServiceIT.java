package org.fundacionsiervos.management.persistence;

import org.fundacionsiervos.management.inventory.entity.*;
import org.fundacionsiervos.management.inventory.repository.InventoryMovementRepository;
import org.fundacionsiervos.management.inventory.service.StockService;
import org.fundacionsiervos.management.product.entity.AcquisitionType;
import org.fundacionsiervos.management.product.entity.Product;
import org.fundacionsiervos.management.support.AbstractIntegrationTest;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class StockServiceIT extends AbstractIntegrationTest {
    @Autowired InventoryMovementRepository movements;
    @Autowired StockService stock;

    private Product product(String code) {
        return saveProduct(link(saveSupplier("PR3" + code), saveCategory(code)), "01", null);
    }

    private void move(Product p, MovementDirection d, MovementReason r, int q, String date) {
        movements.save(InventoryMovement.builder().product(p).direction(d).reason(r)
                .quantity(q).movementDate(LocalDate.parse(date)).build());
    }

    @Test
    void noMovementsIsZero() {
        Product p = product("01");
        assertEquals(0, stock.getStock(p.getId(), null));
        assertTrue(stock.getStockByAcquisitionType(p.getId(), null).isEmpty());
    }

    @Test
    void entriesMinusExitsWithInclusiveDateCut() {
        Product p = product("01");
        move(p, MovementDirection.IN, MovementReason.PURCHASE, 10, "2026-08-01");
        move(p, MovementDirection.OUT, MovementReason.REPAIR, 3, "2026-08-31");
        move(p, MovementDirection.IN, MovementReason.REPAIRED, 3, "2026-09-02");

        assertEquals(10, stock.getStock(p.getId(), LocalDate.parse("2026-08-30")));
        assertEquals(7, stock.getStock(p.getId(), LocalDate.parse("2026-08-31")));
        assertEquals(10, stock.getStock(p.getId(), null));
        assertEquals(0, stock.getStock(p.getId(), LocalDate.parse("2026-07-01")));
        assertEquals(7, stock.getStockByAcquisitionType(p.getId(), LocalDate.parse("2026-08-31"))
                .get(AcquisitionType.GYE_COMPRADA));
    }

    @Test
    void productsAreIsolated() {
        Product a = product("01");
        Product b = product("02");
        move(a, MovementDirection.IN, MovementReason.PURCHASE, 5, "2026-08-01");
        assertEquals(0, stock.getStock(b.getId(), null));
    }
}
