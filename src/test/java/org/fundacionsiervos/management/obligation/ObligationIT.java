package org.fundacionsiervos.management.obligation;

import org.fundacionsiervos.management.product.entity.AcquisitionType;
import org.fundacionsiervos.management.product.entity.Product;
import org.fundacionsiervos.management.support.AbstractIntegrationTest;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;

import java.time.LocalDate;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class ObligationIT extends AbstractIntegrationTest {
    private static final String JSON = MediaType.APPLICATION_JSON_VALUE;

    private Product consigned;
    private Long customerId;

    @BeforeEach
    void setUp() throws Exception {
        var link = link(saveSupplier("PR21"), saveCategory("01"));
        consigned = saveProduct(link, "01", null, AcquisitionType.GYE_CONSIGNACION);
        mockMvc.perform(post("/customers").contentType(JSON).content("{\"name\":\"Ana\"}")).andExpect(status().isCreated());
        customerId = jdbc.queryForObject("SELECT id FROM customers", Long.class);
        mockMvc.perform(post("/inventory/entries").contentType(JSON).content("{\"supplierId\":" + link.supplier().getId()
                        + ",\"reason\":\"CONSIGNMENT\",\"movementDate\":\"" + LocalDate.now() + "\",\"lines\":[{\"productId\":"
                        + consigned.getId() + ",\"quantity\":9,\"unitCost\":5}]}"))
                .andExpect(status().isCreated());
    }

    private void sell(String extra) throws Exception {
        mockMvc.perform(post("/sales").contentType(JSON).content("{\"customerId\":" + customerId + ",\"saleDate\":\""
                        + LocalDate.now() + "\"," + extra + "\"lines\":[{\"productId\":" + consigned.getId() + ",\"quantity\":2}]}"))
                .andExpect(status().isCreated());
    }

    @Test
    void sellingConsignedGoodsOwesTheSupplierItsCostUntilPaid() throws Exception {
        sell("\"payments\":[{\"method\":\"CASH\",\"amount\":30}],");

        mockMvc.perform(get("/obligations/suppliers"))
                .andExpect(jsonPath("$[0].supplierCode").value("PR21"))
                .andExpect(jsonPath("$[0].amount").value(10.0))
                .andExpect(jsonPath("$[0].saleNumber").value(1));
        Long line = jdbc.queryForObject("SELECT id FROM sale_lines", Long.class);
        String pay = "{\"lineIds\":[" + line + "]}";

        mockMvc.perform(post("/obligations/suppliers/pay").contentType(JSON).content(pay)).andExpect(status().isNoContent());
        mockMvc.perform(get("/obligations/suppliers")).andExpect(jsonPath("$.length()").value(0));
        mockMvc.perform(get("/obligations/suppliers").param("includePaid", "true"))
                .andExpect(jsonPath("$[0].paidDate").value(LocalDate.now().toString()));
        mockMvc.perform(post("/obligations/suppliers/pay").contentType(JSON).content(pay)).andExpect(status().isConflict());
    }

    @Test
    void creditNotesWithABalanceAreListedAndMarkedOverdue() throws Exception {
        sell("\"type\":\"CREDIT\",\"dueDate\":\"" + LocalDate.now() + "\",");

        mockMvc.perform(get("/obligations/receivables"))
                .andExpect(jsonPath("$[0].customerName").value("Ana"))
                .andExpect(jsonPath("$[0].balance").value(30.0))
                .andExpect(jsonPath("$[0].overdue").value(false));
        jdbc.update("UPDATE sales SET due_date = ?", LocalDate.now().minusDays(1));
        mockMvc.perform(get("/obligations/receivables")).andExpect(jsonPath("$[0].overdue").value(true));
    }

    @Test
    void theSummaryAddsBothSidesAndSeparatesOverdueFromDueSoon() throws Exception {
        sell("\"payments\":[{\"method\":\"CASH\",\"amount\":30}],");
        sell("\"type\":\"CREDIT\",\"dueDate\":\"" + LocalDate.now().plusDays(3) + "\",");

        mockMvc.perform(get("/obligations/summary"))
                .andExpect(jsonPath("$.toPaySuppliers").value(20.0))
                .andExpect(jsonPath("$.supplierDebts").value(2))
                .andExpect(jsonPath("$.toCollect").value(30.0))
                .andExpect(jsonPath("$.dueSoon.length()").value(1))
                .andExpect(jsonPath("$.overdue.length()").value(0));
    }

    @Test
    void unsoldConsignedGoodsAreListedWithTheirCostAndAge() throws Exception {
        sell("\"payments\":[{\"method\":\"CASH\",\"amount\":30}],");

        mockMvc.perform(get("/obligations/consigned"))
                .andExpect(jsonPath("$[0].quantity").value(7))
                .andExpect(jsonPath("$[0].value").value(35.0))
                .andExpect(jsonPath("$[0].since").value(LocalDate.now().toString()));
    }

    @Test
    void goodsReturnedAfterPayingTheSupplierBecomeCreditForTheNextPayment() throws Exception {
        sell("\"payments\":[{\"method\":\"CASH\",\"amount\":30}],");
        Long sale = jdbc.queryForObject("SELECT id FROM sales", Long.class);
        Long first = jdbc.queryForObject("SELECT id FROM sale_lines", Long.class);
        pay(first);

        mockMvc.perform(post("/sales/{id}/returns", sale).contentType(JSON).content("{\"date\":\"" + LocalDate.now()
                        + "\",\"refund\":15,\"refundMethod\":\"CASH\",\"lines\":[{\"lineId\":" + first + ",\"quantity\":1}]}"))
                .andExpect(status().isOk());
        mockMvc.perform(get("/obligations/suppliers/credits")).andExpect(jsonPath("$[0].amount").value(5.0));
        mockMvc.perform(get("/obligations/suppliers").param("includePaid", "true"))
                .andExpect(jsonPath("$[0].amount").value(10.0));

        sell("\"payments\":[{\"method\":\"CASH\",\"amount\":30}],");
        mockMvc.perform(get("/obligations/summary")).andExpect(jsonPath("$.toPaySuppliers").value(5.0));
        pay(jdbc.queryForObject("SELECT MAX(id) FROM sale_lines", Long.class));
        mockMvc.perform(get("/obligations/suppliers/credits")).andExpect(jsonPath("$.length()").value(0));
    }

    private void pay(Long line) throws Exception {
        mockMvc.perform(post("/obligations/suppliers/pay").contentType(JSON).content("{\"lineIds\":[" + line + "]}"))
                .andExpect(status().isNoContent());
    }
}
