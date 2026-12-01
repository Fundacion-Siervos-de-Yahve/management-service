package org.fundacionsiervos.management.config;

import org.fundacionsiervos.management.support.AbstractIntegrationTest;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class ErrorHandlingIT extends AbstractIntegrationTest {

    @Test
    void invalidCodeInPathIs400() throws Exception {
        var l = link(saveSupplier("PR21"), saveCategory("01"));
        mockMvc.perform(post("/products/variants").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"supplierId\":" + l.supplier().getId() + ",\"categoryId\":" + l.category().getId() + ",\"productCode\":\"abc\",\"variant\":\"Roja\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").isNotEmpty());
    }
}
