package org.fundacionsiervos.management.inventory;

import org.fundacionsiervos.management.inventory.service.StockService;
import org.fundacionsiervos.management.product.entity.Product;
import org.fundacionsiervos.management.support.AbstractIntegrationTest;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class KardexIT extends AbstractIntegrationTest {
    @Autowired StockService stock;
    Product p;
    Long supplierId;

    @BeforeEach
    void setUp() {
        var l = link(saveSupplier("PR21"), saveCategory("01"));
        supplierId = l.supplier().getId();
        p = saveProduct(l, "01", null);
    }

    private void move(String kind, String reason, String date, int q, String extra) throws Exception {
        mockMvc.perform(post("/inventory/" + kind).contentType(MediaType.APPLICATION_JSON)
                .content("{\"supplierId\":" + supplierId + ",\"reason\":\"" + reason + "\",\"movementDate\":\"" + date
                        + "\",\"reference\":\"ref\",\"lines\":[{\"productId\":" + p.getId() + ",\"quantity\":" + q + extra + "}]}"))
                .andExpect(status().isCreated());
    }

    @Test
    void ordersByDateAndShowsRunningBalance() throws Exception {
        move("entries", "PURCHASE", "2026-01-10", 10, ",\"unitCost\":5");
        move("exits", "REPAIR", "2026-01-20", 3, "");
        move("entries", "REPAIRED", "2026-01-05", 2, "");   // registered last, dated first

        mockMvc.perform(get("/inventory/kardex/products/{id}", p.getId()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.movements.length()").value(3))
                .andExpect(jsonPath("$.movements[0].reason").value("REPAIRED"))
                .andExpect(jsonPath("$.movements[0].balance").value(2))
                .andExpect(jsonPath("$.movements[1].direction").value("IN"))
                .andExpect(jsonPath("$.movements[1].balance").value(12))
                .andExpect(jsonPath("$.movements[1].unitCost").value(5.0))
                .andExpect(jsonPath("$.movements[2].direction").value("OUT"))
                .andExpect(jsonPath("$.movements[2].balance").value(9))
                .andExpect(jsonPath("$.finalBalance").value(9));
        assertEquals(9, stock.getStock(p.getId(), null));
    }

    @Test
    void productWithoutMovementsHasEmptyKardex() throws Exception {
        mockMvc.perform(get("/inventory/kardex/products/{id}", p.getId()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.movements.length()").value(0))
                .andExpect(jsonPath("$.finalBalance").value(0));
    }

    @Test
    void unknownProductIs404() throws Exception {
        mockMvc.perform(get("/inventory/kardex/products/{id}", UNKNOWN_ID)).andExpect(status().isNotFound());
    }

    @Test
    void kardexIsReadOnly() throws Exception {
        mockMvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders
                .delete("/inventory/kardex/products/{id}", p.getId())).andExpect(status().is4xxClientError());
        mockMvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders
                .put("/inventory/kardex/products/{id}", p.getId())).andExpect(status().is4xxClientError());
    }
}
