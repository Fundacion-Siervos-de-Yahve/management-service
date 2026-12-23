package org.fundacionsiervos.management.inventory;

import org.fundacionsiervos.management.inventory.service.ClosingService;
import org.fundacionsiervos.management.product.entity.Product;
import org.fundacionsiervos.management.support.AbstractIntegrationTest;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;

import java.time.LocalDate;
import java.time.YearMonth;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class ClosingIT extends AbstractIntegrationTest {
    private static final String JSON = MediaType.APPLICATION_JSON_VALUE;
    private static final String URL = "/inventory/closings";

    @Autowired ClosingService closingService;

    private final YearMonth lastMonth = YearMonth.now().minusMonths(1);
    private final YearMonth twoMonthsAgo = YearMonth.now().minusMonths(2);
    private Product product;
    private Long supplierId;

    @BeforeEach
    void setUp() {
        var link = link(saveSupplier("PR21"), saveCategory("01"));
        supplierId = link.supplier().getId();
        product = saveProduct(link, "01", null);
    }

    private int entry(LocalDate date, int quantity) throws Exception {
        return mockMvc.perform(post("/inventory/entries").contentType(JSON).content("{\"supplierId\":" + supplierId
                        + ",\"reason\":\"PURCHASE\",\"movementDate\":\"" + date + "\",\"lines\":[{\"productId\":"
                        + product.getId() + ",\"quantity\":" + quantity + ",\"unitCost\":5}]}"))
                .andReturn().getResponse().getStatus();
    }

    private int close(String period) throws Exception {
        return mockMvc.perform(post(URL).contentType(JSON).content("{\"period\":\"" + period + "\"}"))
                .andReturn().getResponse().getStatus();
    }

    @Test
    void closingKeepsASnapshotAndLocksThePast() throws Exception {
        assertEquals(201, entry(lastMonth.atDay(3), 4));
        assertEquals(201, entry(LocalDate.now(), 2));

        assertEquals(201, close(lastMonth.toString()));

        mockMvc.perform(get(URL))
                .andExpect(jsonPath("$[0].period").value(lastMonth.toString()))
                .andExpect(jsonPath("$[0].automatic").value(false))
                .andExpect(jsonPath("$[0].totalQuantity").value(4))
                .andExpect(jsonPath("$[0].totalValue").value(20.0));
        Long id = jdbc.queryForObject("SELECT id FROM inventory_closings", Long.class);
        jdbc.update("UPDATE products SET name = 'Otro nombre' WHERE id = ?", product.getId());
        mockMvc.perform(get(URL + "/{id}", id))
                .andExpect(jsonPath("$.lines[0].name").value("Bandera"))
                .andExpect(jsonPath("$.lines[0].quantity").value(4));

        assertEquals(409, entry(lastMonth.atEndOfMonth(), 1));
        assertEquals(409, entry(twoMonthsAgo.atDay(1), 1));
        mockMvc.perform(post("/inventory/exits").contentType(JSON).content("{\"supplierId\":" + supplierId
                        + ",\"reason\":\"REPAIR\",\"movementDate\":\"" + lastMonth.atDay(5) + "\",\"lines\":[{\"productId\":"
                        + product.getId() + ",\"quantity\":1}]}"))
                .andExpect(status().isConflict());
        assertEquals(409, close(lastMonth.toString()));
        assertEquals(409, close(twoMonthsAgo.toString()));
    }

    @Test
    void aMonthThatHasNotEndedCannotBeClosed() throws Exception {
        assertEquals(409, close(YearMonth.now().plusMonths(1).toString()));
        assertEquals(400, close("2026-13"));
    }

    @Test
    void endedMonthsAreClosedAutomaticallyFromTheMonthTheFirstMovementWasRecorded() throws Exception {
        assertEquals(201, entry(twoMonthsAgo.atDay(3), 4));
        // recorded today: the current month has not ended, so nothing closes yet
        assertEquals(0, closingService.closeEndedMonths());

        jdbc.update("UPDATE inventory_movements SET created_at = ?", twoMonthsAgo.atDay(3).atStartOfDay());

        assertEquals(2, closingService.closeEndedMonths());
        assertEquals(0, closingService.closeEndedMonths());
        mockMvc.perform(get(URL))
                .andExpect(jsonPath("$[0].period").value(lastMonth.toString()))
                .andExpect(jsonPath("$[0].automatic").value(true))
                .andExpect(jsonPath("$[1].period").value(twoMonthsAgo.toString()));
    }

    @Test
    void statusListsTheMonthsThatCanBeClosed() throws Exception {
        assertEquals(201, entry(LocalDate.now(), 1));
        jdbc.update("UPDATE inventory_movements SET created_at = ?", lastMonth.atDay(1).atStartOfDay());

        mockMvc.perform(get(URL + "/status"))
                .andExpect(jsonPath("$.lockedUntil").doesNotExist())
                .andExpect(jsonPath("$.closablePeriods[0]").value(lastMonth.toString()));
    }

    @Test
    void anUnknownClosingIs404() throws Exception {
        mockMvc.perform(get(URL + "/{id}", UNKNOWN_ID)).andExpect(status().isNotFound());
    }
}
