package org.fundacionsiervos.management.user;

import org.fundacionsiervos.management.product.entity.Product;
import org.fundacionsiervos.management.support.AbstractIntegrationTest;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithMockUser;

import java.time.LocalDate;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class AuthorshipIT extends AbstractIntegrationTest {
    private static final String JSON = MediaType.APPLICATION_JSON_VALUE;

    @Test
    @WithMockUser(username = "maria")
    void entriesAndSalesKeepWhoMadeThem() throws Exception {
        Product product = saveProduct(link(saveSupplier("05"), saveCategory("01")), "01", null);
        String today = LocalDate.now().toString();
        mockMvc.perform(post("/inventory/entries").contentType(JSON).content("{\"supplierId\":" + product.getSupplier().getId()
                        + ",\"reason\":\"PURCHASE\",\"movementDate\":\"" + today + "\",\"lines\":[{\"productId\":"
                        + product.getId() + ",\"quantity\":5,\"unitCost\":10}]}"))
                .andExpect(status().isCreated());
        mockMvc.perform(post("/customers").contentType(JSON).content("{\"name\":\"Ana\"}")).andExpect(status().isCreated());
        Long customerId = jdbc.queryForObject("SELECT id FROM customers", Long.class);
        mockMvc.perform(post("/sales").contentType(JSON).content("{\"customerId\":" + customerId + ",\"saleDate\":\"" + today
                        + "\",\"payments\":[{\"method\":\"CASH\",\"amount\":15}],\"lines\":[{\"productId\":" + product.getId()
                        + ",\"quantity\":1}]}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.createdBy").value("maria"))
                .andExpect(jsonPath("$.payments[0].createdBy").value("maria"));

        mockMvc.perform(get("/inventory/kardex/products/{id}", product.getId()))
                .andExpect(jsonPath("$.movements[0].createdBy").value("maria"));
    }
}
