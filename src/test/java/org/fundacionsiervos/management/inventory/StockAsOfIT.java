package org.fundacionsiervos.management.inventory;

import org.fundacionsiervos.management.inventory.service.StockService;
import org.fundacionsiervos.management.product.entity.AcquisitionType;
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

class StockAsOfIT extends AbstractIntegrationTest {
    private static final String AS_OF_URL = "/inventory/stock/as-of";
    private static final String FAR_FUTURE = "2999-01-01";

    @Autowired StockService stock;
    Product red, blue, other;
    Long supplier1, supplier2;

    @BeforeEach
    void setUp() throws Exception {
        var l1 = link(saveSupplier("PR01"), saveCategory("01"));
        var l2 = link(saveSupplier("PR02"), l1.category());
        supplier1 = l1.supplier().getId();
        supplier2 = l2.supplier().getId();
        red = saveProduct(l1, "01", "Roja");
        blue = saveProduct(l1, "01", "Azul", AcquisitionType.GYE_CONSIGNACION);
        other = saveProduct(l2, "01", null);

        entry(supplier1, red, "2026-08-01", 10);
        entry(supplier1, blue, "2026-08-31", 4);
        exit(supplier1, red, "2026-08-31", 3);
        entry(supplier1, red, "2026-09-02", 5);
        entry(supplier2, other, "2026-08-15", 7);
    }

    private void entry(Long supplierId, Product p, String date, int q) throws Exception {
        mockMvc.perform(post("/inventory/entries").contentType(MediaType.APPLICATION_JSON)
                .content("{\"supplierId\":" + supplierId + ",\"reason\":\"PURCHASE\",\"movementDate\":\"" + date
                        + "\",\"lines\":[{\"productId\":" + p.getId() + ",\"quantity\":" + q + ",\"unitCost\":5}]}"))
                .andExpect(status().isCreated());
    }

    private void exit(Long supplierId, Product p, String date, int q) throws Exception {
        mockMvc.perform(post("/inventory/exits").contentType(MediaType.APPLICATION_JSON)
                .content("{\"supplierId\":" + supplierId + ",\"reason\":\"REPAIR\",\"movementDate\":\"" + date
                        + "\",\"lines\":[{\"productId\":" + p.getId() + ",\"quantity\":" + q + "}]}"))
                .andExpect(status().isCreated());
    }

    @Test
    void cutOffIncludesTheExactDayAndExcludesLaterMovements() throws Exception {
        mockMvc.perform(get(AS_OF_URL).param("date", "2026-08-31").param("supplierId", supplier1.toString()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.suppliers.length()").value(1))
                .andExpect(jsonPath("$.suppliers[0].supplierCode").value("PR01"))
                .andExpect(jsonPath("$.suppliers[0].totalQuantity").value(11))
                .andExpect(jsonPath("$.suppliers[0].products[?(@.variant=='Roja')].quantity").value(7))
                .andExpect(jsonPath("$.suppliers[0].products[?(@.variant=='Azul')].quantity").value(4));
    }

    @Test
    void groupsBySupplierAndKeepsZeroQuantityProducts() throws Exception {
        mockMvc.perform(get(AS_OF_URL).param("date", "2026-08-10"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.suppliers.length()").value(2))
                .andExpect(jsonPath("$.suppliers[0].products.length()").value(2))
                .andExpect(jsonPath("$.suppliers[0].totalQuantity").value(10))
                .andExpect(jsonPath("$.suppliers[1].supplierCode").value("PR02"))
                .andExpect(jsonPath("$.suppliers[1].totalQuantity").value(0));
    }

    @Test
    void dateBeforeAnyMovementReturnsZerosWithoutError() throws Exception {
        mockMvc.perform(get(AS_OF_URL).param("date", "2000-01-01"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.suppliers[*].totalQuantity").value(org.hamcrest.Matchers.everyItem(
                        org.hamcrest.Matchers.is(0))));
    }

    @Test
    void currentDateMatchesTheGeneralStockQuery() throws Exception {
        for (Product p : new Product[]{red, blue, other}) {
            mockMvc.perform(get(AS_OF_URL).param("date", FAR_FUTURE))
                    .andExpect(jsonPath("$.suppliers[*].products[?(@.productId==" + p.getId() + ")].quantity")
                            .value(stock.getStock(p.getId(), null)));
        }
        assertEquals(12, stock.getStock(red.getId(), null));
    }

    @Test
    void filtersByAcquisitionTypeAndCombinesWithSupplier() throws Exception {
        mockMvc.perform(get(AS_OF_URL).param("date", FAR_FUTURE).param("acquisitionType", "GYE_CONSIGNACION"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.suppliers.length()").value(1))
                .andExpect(jsonPath("$.suppliers[0].products.length()").value(1))
                .andExpect(jsonPath("$.suppliers[0].products[0].variant").value("Azul"));
        mockMvc.perform(get(AS_OF_URL).param("date", FAR_FUTURE).param("acquisitionType", "GYE_CONSIGNACION")
                        .param("supplierId", supplier2.toString()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.suppliers.length()").value(0));
    }

    @Test
    void missingDateDefaultsToTodayAndInvalidDateIs400() throws Exception {
        mockMvc.perform(get(AS_OF_URL))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.asOf").value(java.time.LocalDate.now().toString()));
        mockMvc.perform(get(AS_OF_URL).param("date", "31-08-2026")).andExpect(status().isBadRequest());
    }

    @Test
    void filtersByTheModalityRecordedOnTheMovementNotTheCurrentOne() throws Exception {
        jdbc.update("UPDATE products SET acquisition_type = 'GYE_COMPRADA' WHERE id = ?", blue.getId());

        mockMvc.perform(get(AS_OF_URL).param("date", FAR_FUTURE).param("acquisitionType", "GYE_CONSIGNACION"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.suppliers[0].products[0].variant").value("Azul"))
                .andExpect(jsonPath("$.suppliers[0].products[0].quantity").value(4));
    }
}
