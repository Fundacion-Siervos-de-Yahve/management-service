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
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class ProformaIT extends AbstractIntegrationTest {
    private static final String JSON = MediaType.APPLICATION_JSON_VALUE;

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
    }

    private String proforma(int quantity) {
        return "{\"customerId\":" + customerId + ",\"date\":\"" + LocalDate.now() + "\",\"transport\":2,\"lines\":[{\"productId\":"
                + product.getId() + ",\"quantity\":" + quantity + "}]}";
    }

    @Test
    void quotesWithoutStockOrReservationAndCanBeEdited() throws Exception {
        mockMvc.perform(post("/proformas").contentType(JSON).content(proforma(3)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.code").value("001-" + LocalDate.now().getYear()))
                .andExpect(jsonPath("$.total").value(47.0));
        Long id = jdbc.queryForObject("SELECT id FROM proformas", Long.class);

        mockMvc.perform(put("/proformas/{id}", id).contentType(JSON).content(proforma(1)))
                .andExpect(jsonPath("$.total").value(17.0))
                .andExpect(jsonPath("$.lines.length()").value(1));
        mockMvc.perform(get("/proformas")).andExpect(jsonPath("$.length()").value(1));
        mockMvc.perform(get("/proformas/{id}", UNKNOWN_ID)).andExpect(status().isNotFound());
        assertEquals(0, stock.getStock(product.getId(), null));
    }

    @Test
    void aSaleFromAProformaUsesTheCurrentPriceAndConvertsItOnlyOnce() throws Exception {
        mockMvc.perform(post("/proformas").contentType(JSON).content(proforma(2))).andExpect(status().isCreated());
        Long id = jdbc.queryForObject("SELECT id FROM proformas", Long.class);
        mockMvc.perform(post("/inventory/entries").contentType(JSON).content("{\"supplierId\":" + supplierId
                        + ",\"reason\":\"PURCHASE\",\"movementDate\":\"" + LocalDate.now() + "\",\"lines\":[{\"productId\":"
                        + product.getId() + ",\"quantity\":9,\"unitCost\":5}]}"))
                .andExpect(status().isCreated());
        jdbc.update("UPDATE products SET current_sale_price = 20 WHERE id = ?", product.getId());
        String sale = "{\"customerId\":" + customerId + ",\"saleDate\":\"" + LocalDate.now() + "\",\"proformaId\":" + id
                + ",\"payments\":[{\"method\":\"CASH\",\"amount\":40}],\"lines\":[{\"productId\":" + product.getId() + ",\"quantity\":2}]}";

        mockMvc.perform(post("/sales").contentType(JSON).content(sale))
                .andExpect(status().isCreated()).andExpect(jsonPath("$.total").value(40.0));

        mockMvc.perform(get("/proformas/{id}", id)).andExpect(jsonPath("$.saleId").isNumber());
        mockMvc.perform(post("/sales").contentType(JSON).content(sale)).andExpect(status().isConflict());
        mockMvc.perform(put("/proformas/{id}", id).contentType(JSON).content(proforma(1))).andExpect(status().isConflict());
        assertEquals(7, stock.getStock(product.getId(), null));
    }
}
