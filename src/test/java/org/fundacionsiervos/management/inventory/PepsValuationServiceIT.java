package org.fundacionsiervos.management.inventory;

import org.fundacionsiervos.management.inventory.service.PepsValuationService;
import org.fundacionsiervos.management.inventory.service.StockService;
import org.fundacionsiervos.management.product.entity.Product;
import org.fundacionsiervos.management.product.exception.ProductNotFoundException;
import org.fundacionsiervos.management.support.AbstractIntegrationTest;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;

import java.math.BigDecimal;
import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class PepsValuationServiceIT extends AbstractIntegrationTest {
    @Autowired PepsValuationService valuation;
    @Autowired StockService stock;
    Product product;
    Long supplierId;

    @BeforeEach
    void setUp() {
        var l = link(saveSupplier("PR21"), saveCategory("01"));
        supplierId = l.supplier().getId();
        product = saveProduct(l, "01", null);
    }

    private void move(String kind, String reason, String date, int q, String cost) throws Exception {
        String costJson = cost == null ? "" : ",\"unitCost\":" + cost;
        mockMvc.perform(post("/inventory/" + kind).contentType(MediaType.APPLICATION_JSON)
                .content("{\"supplierId\":" + supplierId + ",\"reason\":\"" + reason + "\",\"movementDate\":\"" + date
                        + "\",\"lines\":[{\"productId\":" + product.getId() + ",\"quantity\":" + q + costJson + "}]}"))
                .andExpect(status().isCreated());
    }

    @Test
    void valuesTheStoryExampleAndMatchesTheStock() throws Exception {
        move("entries", "PURCHASE", "2026-08-01", 10, "5");
        move("entries", "PURCHASE", "2026-08-02", 10, "6");
        move("exits", "REPAIR", "2026-08-03", 12, null);

        var result = valuation.valuate(product.getId(), null);
        assertEquals(0, new BigDecimal("48").compareTo(result.remainingValue()));
        assertEquals(stock.getStock(product.getId(), null), result.remainingQuantity());
    }

    @Test
    void cutOffDateIgnoresLaterMovements() throws Exception {
        move("entries", "PURCHASE", "2026-08-01", 10, "5");
        move("entries", "PURCHASE", "2026-08-02", 10, "6");
        move("exits", "REPAIR", "2026-08-03", 12, null);

        var result = valuation.valuate(product.getId(), LocalDate.of(2026, 8, 2));
        assertEquals(20, result.remainingQuantity());
        assertEquals(0, new BigDecimal("110").compareTo(result.remainingValue()));
    }

    @Test
    void unknownProductIsNotFound() {
        assertThrows(ProductNotFoundException.class, () -> valuation.valuate(UNKNOWN_ID, null));
    }
}
