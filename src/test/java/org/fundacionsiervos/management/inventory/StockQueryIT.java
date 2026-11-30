package org.fundacionsiervos.management.inventory;

import org.fundacionsiervos.management.product.entity.AcquisitionType;
import org.fundacionsiervos.management.product.entity.Product;
import org.fundacionsiervos.management.support.AbstractIntegrationTest;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class StockQueryIT extends AbstractIntegrationTest {
    Product red, blue;
    Long supplierId;
    org.fundacionsiervos.management.category.entity.Category category;

    @BeforeEach
    void setUp() {
        category = saveCategory("01");
        var l = link(saveSupplier("PR01"), category);
        supplierId = l.supplier().getId();
        red = saveProduct(l, "01", "Roja", AcquisitionType.GYE_CONSIGNACION);
        blue = saveProduct(l, "01", "Azul");
    }

    private void entry(Product p, int q) throws Exception {
        mockMvc.perform(post("/inventory/entries").contentType(MediaType.APPLICATION_JSON)
                .content("{\"supplierId\":" + supplierId + ",\"reason\":\"PURCHASE\",\"movementDate\":\"2026-01-01\","
                        + "\"lines\":[{\"productId\":" + p.getId() + ",\"quantity\":" + q + ",\"unitCost\":5}]}"))
                .andExpect(status().isCreated());
    }

    @Test
    void stockByProductId() throws Exception {
        entry(red, 7);
        mockMvc.perform(get("/inventory/stock/products/{id}", red.getId()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.quantity").value(7))
                .andExpect(jsonPath("$.hasMovements").value(true))
                .andExpect(jsonPath("$.byAcquisitionType.GYE_CONSIGNACION").value(7));
    }

    @Test
    void productWithoutMovementsIsZeroNotNotFound() throws Exception {
        mockMvc.perform(get("/inventory/stock/products/{id}", blue.getId()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.quantity").value(0))
                .andExpect(jsonPath("$.hasMovements").value(false));
    }

    @Test
    void unknownProductIs404() throws Exception {
        mockMvc.perform(get("/inventory/stock/products/{id}", UNKNOWN_ID))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.message").isNotEmpty());
    }

    @Test
    void stockByGroupListsEveryVariant() throws Exception {
        entry(red, 3);
        mockMvc.perform(get("/inventory/stock").param("supplierId", supplierId.toString()).param("categoryId", category.getId().toString()).param("code", "1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(2))
                .andExpect(jsonPath("$[?(@.variant=='Roja')].quantity").value(3))
                .andExpect(jsonPath("$[?(@.variant=='Azul')].quantity").value(0));
    }

    @Test
    void unknownGroupIs404() throws Exception {
        mockMvc.perform(get("/inventory/stock").param("supplierId", supplierId.toString()).param("categoryId", category.getId().toString()).param("code", "9"))
                .andExpect(status().isNotFound());
    }

    @Test
    void nonNumericCodeIs400() throws Exception {
        mockMvc.perform(get("/inventory/stock").param("supplierId", supplierId.toString()).param("categoryId", category.getId().toString()).param("code", "abc"))
                .andExpect(status().isBadRequest());
    }
}
