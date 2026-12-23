package org.fundacionsiervos.management.sale;

import org.fundacionsiervos.management.inventory.service.StockService;
import org.fundacionsiervos.management.product.entity.Product;
import org.fundacionsiervos.management.support.AbstractIntegrationTest;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;

import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class SaleIT extends AbstractIntegrationTest {
    private static final String JSON = MediaType.APPLICATION_JSON_VALUE;
    private static final String YEAR = String.format("%02d", LocalDate.now().getYear() % 100);

    @Autowired StockService stock;
    private Product product;
    private Long supplierId;
    private Long customerId;

    @BeforeEach
    void setUp() throws Exception {
        var link = link(saveSupplier("PR21"), saveCategory("01"));
        supplierId = link.supplier().getId();
        product = saveProduct(link, "01", null);
        mockMvc.perform(post("/customers").contentType(JSON).content("{\"name\":\"Ana\"}")).andExpect(status().isCreated());
        customerId = jdbc.queryForObject("SELECT id FROM customers", Long.class);
        entry(10, 5);
        entry(10, 8);
    }

    private void entry(int quantity, int cost) throws Exception {
        mockMvc.perform(post("/inventory/entries").contentType(JSON).content("{\"supplierId\":" + supplierId
                        + ",\"reason\":\"PURCHASE\",\"movementDate\":\"" + LocalDate.now() + "\",\"lines\":[{\"productId\":"
                        + product.getId() + ",\"quantity\":" + quantity + ",\"unitCost\":" + cost + "}]}"))
                .andExpect(status().isCreated());
    }

    private String sale(int quantity, String extra) {
        return "{\"customerId\":" + customerId + ",\"saleDate\":\"" + LocalDate.now() + "\",\"lines\":[{\"productId\":"
                + product.getId() + ",\"quantity\":" + quantity + "}]" + extra
                + (extra.contains("payments") ? "" : ",\"payments\":[{\"method\":\"CASH\",\"amount\":" + (15 * quantity) + "}]") + "}";
    }

    @Test
    void usesThePvpAddsTheExtrasAndTakesTheStockWithItsPepsCost() throws Exception {
        mockMvc.perform(post("/sales").contentType(JSON).content(sale(12, ",\"transport\":3,\"donation\":2,\"other\":1,\"payments\":[{\"method\":\"CASH\",\"amount\":186}]")))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.number").value(1))
                .andExpect(jsonPath("$.lines[0].unitPrice").value(15.0))
                .andExpect(jsonPath("$.lines[0].unitCost").value(5.5))
                .andExpect(jsonPath("$.subtotal").value(180.0))
                .andExpect(jsonPath("$.total").value(186.0));

        assertEquals(8, stock.getStock(product.getId(), null));
        mockMvc.perform(get("/inventory/kardex/products/{id}", product.getId()))
                .andExpect(jsonPath("$.movements[0].documentCode").value("IMC " + YEAR + "-001"))
                .andExpect(jsonPath("$.movements[1].documentCode").value("IMC " + YEAR + "-002"))
                .andExpect(jsonPath("$.movements[2].reason").value("SALE"))
                .andExpect(jsonPath("$.movements[2].reference").value("N/V 1"))
                .andExpect(jsonPath("$.movements[2].documentCode").doesNotExist());
    }

    @Test
    void sellingMoreThanThereIsFailsAndSavesNothing() throws Exception {
        mockMvc.perform(post("/sales").contentType(JSON).content(sale(21, "")))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.message").value("Solo hay 20 unidades de Bandera"));
        assertEquals(0, jdbc.queryForObject("SELECT COUNT(*) FROM sales", Integer.class));
    }

    @Test
    void cancellingReturnsTheStockAndTheNumberIsNotReused() throws Exception {
        mockMvc.perform(post("/sales").contentType(JSON).content(sale(5, ""))).andExpect(status().isCreated());
        Long id = jdbc.queryForObject("SELECT id FROM sales", Long.class);

        // A paid note cannot be cancelled without saying how the money went back.
        mockMvc.perform(post("/sales/{id}/cancel", id)).andExpect(status().isConflict());
        mockMvc.perform(post("/sales/{id}/cancel", id).contentType(JSON).content("{\"refundMethod\":\"CASH\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("CANCELLED"))
                .andExpect(jsonPath("$.cancelRefund").value(75.0));
        String today = LocalDate.now().toString();
        mockMvc.perform(get("/reports/payments").param("from", today).param("to", today))
                .andExpect(jsonPath("$.length()").value(2))
                .andExpect(jsonPath("$[0].amount").value(75.0))
                .andExpect(jsonPath("$[1].amount").value(-75.0));
        assertEquals(20, stock.getStock(product.getId(), null));
        mockMvc.perform(post("/sales/{id}/cancel", id)).andExpect(status().isConflict());
        mockMvc.perform(post("/sales").contentType(JSON).content(sale(1, "")))
                .andExpect(jsonPath("$.number").value(2));
        mockMvc.perform(get("/sales")).andExpect(jsonPath("$[0].number").value(2));
        mockMvc.perform(get("/sales/{id}", UNKNOWN_ID)).andExpect(status().isNotFound());
    }

    @Test
    void saleReasonsCannotBeTypedByHandAndExitsHaveTheirOwnSequence() throws Exception {
        String exit = "{\"supplierId\":" + supplierId + ",\"reason\":\"%s\",\"movementDate\":\"" + LocalDate.now()
                + "\",\"lines\":[{\"productId\":" + product.getId() + ",\"quantity\":1}]}";
        mockMvc.perform(post("/inventory/exits").contentType(JSON).content(exit.formatted("SALE")))
                .andExpect(status().isBadRequest());
        mockMvc.perform(post("/inventory/exits").contentType(JSON).content(exit.formatted("REPAIR")))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$[0].movement.documentCode").value("EMC " + YEAR + "-001"));
    }

    @Test
    void aServiceWrittenByHandHasItsOwnPriceAndMovesNoStock() throws Exception {
        String body = "{\"customerId\":" + customerId + ",\"saleDate\":\"" + LocalDate.now()
                + "\",\"lines\":[{\"description\":\"Restauración de cáliz\",\"unitPrice\":180,\"quantity\":1}],"
                + "\"payments\":[{\"method\":\"CASH\",\"amount\":180}]}";
        mockMvc.perform(post("/sales").contentType(JSON).content(body))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.total").value(180.0))
                .andExpect(jsonPath("$.lines[0].name").value("Restauración de cáliz"));
        assertEquals(20, stock.getStock(product.getId(), null));
        mockMvc.perform(get("/sales/reserved")).andExpect(status().isOk());
        mockMvc.perform(post("/sales").contentType(JSON).content(body.replace("\"unitPrice\":180,", "")))
                .andExpect(status().isConflict());
    }
}
