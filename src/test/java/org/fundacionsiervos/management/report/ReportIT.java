package org.fundacionsiervos.management.report;

import org.fundacionsiervos.management.product.entity.AcquisitionType;
import org.fundacionsiervos.management.product.entity.Product;
import org.fundacionsiervos.management.support.AbstractIntegrationTest;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;

import java.time.LocalDate;
import java.time.YearMonth;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class ReportIT extends AbstractIntegrationTest {
    private static final String JSON = MediaType.APPLICATION_JSON_VALUE;

    private Product quito;
    private Long customerId;

    @BeforeEach
    void setUp() throws Exception {
        var link = link(quitoSupplier(), saveCategory("01"));
        quito = saveProduct(link, "01", null, AcquisitionType.QUITO);
        mockMvc.perform(post("/customers").contentType(JSON).content("{\"name\":\"Ana\"}")).andExpect(status().isCreated());
        customerId = jdbc.queryForObject("SELECT id FROM customers", Long.class);
        entry(LocalDate.now().minusMonths(2), 10);
        entry(LocalDate.now(), 5);
        mockMvc.perform(post("/sales").contentType(JSON).content("{\"customerId\":" + customerId + ",\"saleDate\":\""
                        + LocalDate.now() + "\",\"payments\":[{\"method\":\"CASH\",\"amount\":45}],\"lines\":[{\"productId\":"
                        + quito.getId() + ",\"quantity\":3}]}"))
                .andExpect(status().isCreated());
    }

    private void entry(LocalDate date, int quantity) throws Exception {
        mockMvc.perform(post("/inventory/entries").contentType(JSON).content("{\"supplierId\":" + quito.getSupplier().getId()
                        + ",\"reason\":\"QUITO_TRANSFER\",\"movementDate\":\"" + date + "\",\"lines\":[{\"productId\":"
                        + quito.getId() + ",\"quantity\":" + quantity + "}]}"))
                .andExpect(status().isCreated());
    }

    @Test
    void quitoReportBalancesTheMonth() throws Exception {
        mockMvc.perform(get("/reports/quito").param("period", YearMonth.now().toString()))
                .andExpect(jsonPath("$.rows[0].quitoCode").value("Q-100"))
                .andExpect(jsonPath("$.rows[0].initialStock").value(10))
                .andExpect(jsonPath("$.rows[0].entries").value(5))
                .andExpect(jsonPath("$.rows[0].sold").value(3))
                .andExpect(jsonPath("$.rows[0].soldValue").value(45.0))
                .andExpect(jsonPath("$.rows[0].finalStock").value(12))
                .andExpect(jsonPath("$.totalSoldValue").value(45.0));
    }

    @Test
    void salesReportShowsCostPriceAndUtilityByModality() throws Exception {
        mockMvc.perform(get("/reports/sales").param("from", LocalDate.now().toString()).param("to", LocalDate.now().toString()))
                .andExpect(jsonPath("$[0].acquisitionType").value("QUITO"))
                .andExpect(jsonPath("$[0].quantity").value(3))
                .andExpect(jsonPath("$[0].totalSale").value(45.0));
    }

    @Test
    void salesReportCanBeLimitedToOneCustomer() throws Exception {
        String today = LocalDate.now().toString();
        mockMvc.perform(get("/reports/sales").param("from", today).param("to", today).param("customerId", customerId.toString()))
                .andExpect(jsonPath("$.length()").value(1));
        mockMvc.perform(get("/reports/sales").param("from", today).param("to", today).param("customerId", String.valueOf(UNKNOWN_ID)))
                .andExpect(jsonPath("$.length()").value(0));
    }

    @Test
    void paymentsReceivedAreListedWithTheirNote() throws Exception {
        String today = LocalDate.now().toString();
        mockMvc.perform(get("/reports/payments").param("from", today).param("to", today))
                .andExpect(jsonPath("$[0].method").value("CASH"))
                .andExpect(jsonPath("$[0].amount").value(45.0))
                .andExpect(jsonPath("$[0].saleNumber").value(1))
                .andExpect(jsonPath("$[0].hasReceipt").value(false));
    }
}
