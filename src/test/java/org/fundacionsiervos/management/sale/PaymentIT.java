package org.fundacionsiervos.management.sale;

import org.fundacionsiervos.management.product.entity.Product;
import org.fundacionsiervos.management.support.AbstractIntegrationTest;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;

import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

class PaymentIT extends AbstractIntegrationTest {
    private static final String JSON = MediaType.APPLICATION_JSON_VALUE;

    private Product product;
    private Long customerId;
    private Long accountId;

    @BeforeEach
    void setUp() throws Exception {
        var link = link(saveSupplier("PR21"), saveCategory("01"));
        product = saveProduct(link, "01", null);
        mockMvc.perform(post("/customers").contentType(JSON).content("{\"name\":\"Ana\"}")).andExpect(status().isCreated());
        customerId = jdbc.queryForObject("SELECT id FROM customers", Long.class);
        accountId = jdbc.queryForObject("SELECT id FROM bank_accounts WHERE number = '3459342000'", Long.class);
        mockMvc.perform(post("/inventory/entries").contentType(JSON).content("{\"supplierId\":" + link.supplier().getId()
                        + ",\"reason\":\"PURCHASE\",\"movementDate\":\"" + LocalDate.now() + "\",\"lines\":[{\"productId\":"
                        + product.getId() + ",\"quantity\":9,\"unitCost\":5}]}"))
                .andExpect(status().isCreated());
    }

    private String sale(String payments) {
        return "{\"customerId\":" + customerId + ",\"saleDate\":\"" + LocalDate.now() + "\",\"payments\":" + payments
                + ",\"lines\":[{\"productId\":" + product.getId() + ",\"quantity\":2}]}";
    }

    @Test
    void cashAndTransferCanBeCombinedAndAReceiptAttached() throws Exception {
        String payments = "[{\"method\":\"CASH\",\"amount\":10},{\"method\":\"TRANSFER\",\"amount\":20,\"bankAccountId\":"
                + accountId + ",\"referenceNumber\":\"123\"}]";
        mockMvc.perform(post("/sales").contentType(JSON).content(sale(payments)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.balance").value(0.0))
                .andExpect(jsonPath("$.payments[1].bankAccount.number").value("3459342000"));
        Long transfer = jdbc.queryForObject("SELECT id FROM sale_payments WHERE method = 'TRANSFER'", Long.class);
        byte[] image = {1, 2, 3};

        mockMvc.perform(multipart("/payments/{id}/receipt", transfer)
                        .file(new MockMultipartFile("file", "foto.png", "image/png", image)))
                .andExpect(status().isNoContent());
        mockMvc.perform(get("/payments/{id}/receipt", transfer))
                .andExpect(content().contentType("image/png")).andExpect(content().bytes(image));
        mockMvc.perform(multipart("/payments/{id}/receipt", transfer)
                        .file(new MockMultipartFile("file", "x.html", "text/html", image)))
                .andExpect(status().isConflict());
        mockMvc.perform(get("/bank-accounts")).andExpect(jsonPath("$.length()").value(2));
    }

    @Test
    void aCashSaleMustBePaidExactly() throws Exception {
        mockMvc.perform(post("/sales").contentType(JSON).content(sale("[{\"method\":\"CASH\",\"amount\":10}]")))
                .andExpect(status().isConflict());
        mockMvc.perform(post("/sales").contentType(JSON).content(sale("[{\"method\":\"CASH\",\"amount\":31}]")))
                .andExpect(status().isConflict());
        mockMvc.perform(post("/sales").contentType(JSON).content(sale("[{\"method\":\"TRANSFER\",\"amount\":30}]")))
                .andExpect(status().isConflict());
        assertEquals(0, jdbc.queryForObject("SELECT COUNT(*) FROM sales", Integer.class));
        assertEquals(1, jdbc.queryForObject("SELECT COUNT(*) FROM inventory_movements", Integer.class));
    }

    @Test
    void aCreditSaleTakesTheStockNowAndIsPaidLater() throws Exception {
        String credit = sale("[]").replace("\"payments\"", "\"type\":\"CREDIT\",\"dueDate\":\"" + LocalDate.now().plusDays(30) + "\",\"payments\"");
        mockMvc.perform(post("/sales").contentType(JSON).content(sale("[]").replace("\"payments\"", "\"type\":\"CREDIT\",\"payments\"")))
                .andExpect(status().isConflict());

        mockMvc.perform(post("/sales").contentType(JSON).content(credit))
                .andExpect(status().isCreated()).andExpect(jsonPath("$.balance").value(30.0));
        Long id = jdbc.queryForObject("SELECT id FROM sales", Long.class);
        assertEquals(2, jdbc.queryForObject("SELECT quantity FROM inventory_movements WHERE reason = 'SALE'", Integer.class));

        String pay = "{\"method\":\"CASH\",\"amount\":%d}";
        mockMvc.perform(post("/sales/{id}/payments", id).contentType(JSON).content(pay.formatted(10)))
                .andExpect(jsonPath("$.balance").value(20.0));
        mockMvc.perform(post("/sales/{id}/payments", id).contentType(JSON).content(pay.formatted(21)))
                .andExpect(status().isConflict());
        mockMvc.perform(post("/sales/{id}/payments", id).contentType(JSON).content(pay.formatted(20)))
                .andExpect(jsonPath("$.balance").value(0.0));
    }

    @Test
    void aPlanReservesTheUnitsAndDeliversWhenPaidInFull() throws Exception {
        String plan = sale("[{\"method\":\"CASH\",\"amount\":10}]").replace("\"payments\"",
                "\"type\":\"PLAN\",\"dueDate\":\"" + LocalDate.now().plusDays(30) + "\",\"payments\"");
        mockMvc.perform(post("/sales").contentType(JSON).content(plan))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.deliveredAt").doesNotExist())
                .andExpect(jsonPath("$.balance").value(20.0));
        Long id = jdbc.queryForObject("SELECT id FROM sales", Long.class);
        assertEquals(0, jdbc.queryForObject("SELECT COUNT(*) FROM inventory_movements WHERE reason = 'SALE'", Integer.class));
        mockMvc.perform(get("/sales/reserved")).andExpect(jsonPath("$." + product.getId()).value(2));
        // 9 in stock, 2 reserved: only 7 can be sold or taken out
        mockMvc.perform(post("/sales").contentType(JSON).content(sale("[{\"method\":\"CASH\",\"amount\":120}]").replace("\"quantity\":2", "\"quantity\":8")))
                .andExpect(status().isConflict());
        Long supplierId = jdbc.queryForObject("SELECT supplier_id FROM products WHERE id = " + product.getId(), Long.class);
        mockMvc.perform(post("/inventory/exits").contentType(JSON).content("{\"supplierId\":" + supplierId
                        + ",\"reason\":\"REPAIR\",\"movementDate\":\"" + LocalDate.now() + "\",\"lines\":[{\"productId\":"
                        + product.getId() + ",\"quantity\":8}]}"))
                .andExpect(status().isBadRequest());

        mockMvc.perform(post("/sales/{id}/payments", id).contentType(JSON).content("{\"method\":\"CASH\",\"amount\":20}"))
                .andExpect(jsonPath("$.deliveredAt").value(LocalDate.now().toString()))
                .andExpect(jsonPath("$.lines[0].unitCost").value(5.0));
        assertEquals(1, jdbc.queryForObject("SELECT COUNT(*) FROM inventory_movements WHERE reason = 'SALE'", Integer.class));
    }

    @Test
    void cancellingAnUndeliveredPlanOnlyFreesTheReservation() throws Exception {
        String plan = sale("[]").replace("\"payments\"",
                "\"type\":\"PLAN\",\"dueDate\":\"" + LocalDate.now().plusDays(30) + "\",\"payments\"");
        mockMvc.perform(post("/sales").contentType(JSON).content(plan)).andExpect(status().isCreated());
        Long id = jdbc.queryForObject("SELECT id FROM sales", Long.class);

        mockMvc.perform(post("/sales/{id}/cancel", id)).andExpect(status().isOk());

        mockMvc.perform(get("/sales/reserved")).andExpect(jsonPath("$." + product.getId()).doesNotExist());
        assertEquals(1, jdbc.queryForObject("SELECT COUNT(*) FROM inventory_movements", Integer.class));
    }

    @Test
    void aReturnPutsUnitsBackAtTheirCostLowersTheDebtAndBlocksCancelling() throws Exception {
        String credit = sale("[{\"method\":\"CASH\",\"amount\":10}]").replace("\"payments\"",
                "\"type\":\"CREDIT\",\"dueDate\":\"" + LocalDate.now().plusDays(30) + "\",\"payments\"");
        mockMvc.perform(post("/sales").contentType(JSON).content(credit)).andExpect(status().isCreated());
        Long id = jdbc.queryForObject("SELECT id FROM sales", Long.class);
        Long lineId = jdbc.queryForObject("SELECT id FROM sale_lines", Long.class);
        String back = "{\"date\":\"" + LocalDate.now() + "\",\"refund\":%d,\"lines\":[{\"lineId\":" + lineId + ",\"quantity\":%d}]}";

        mockMvc.perform(post("/sales/{id}/returns", id).contentType(JSON).content(back.formatted(0, 3)))
                .andExpect(status().isConflict());
        mockMvc.perform(post("/sales/{id}/returns", id).contentType(JSON).content(back.formatted(11, 1)))
                .andExpect(status().isConflict());
        mockMvc.perform(post("/sales/{id}/returns", id).contentType(JSON).content(back.formatted(0, 1)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.lines[0].returnedQuantity").value(1))
                .andExpect(jsonPath("$.balance").value(5.0));

        assertEquals(5.0, jdbc.queryForObject("SELECT unit_cost FROM inventory_movements WHERE reason = 'CUSTOMER_RETURN'", Double.class));
        mockMvc.perform(post("/sales/{id}/cancel", id)).andExpect(status().isConflict());
    }
}
