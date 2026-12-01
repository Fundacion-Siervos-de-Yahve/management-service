package org.fundacionsiervos.management.inventory;

import org.fundacionsiervos.management.inventory.service.StockService;
import org.fundacionsiervos.management.product.entity.Product;
import org.fundacionsiervos.management.support.AbstractIntegrationTest;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;

import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class InventoryControllerIT extends AbstractIntegrationTest {
    @Autowired StockService stock;
    Product p1, p2;
    Long supplierId;

    @BeforeEach
    void setUp() {
        var l = link(saveSupplier("PR21"), saveCategory("01"));
        supplierId = l.supplier().getId();
        p1 = saveProduct(l, "01", "Roja");
        p2 = saveProduct(l, "01", "Azul");
    }

    private String body(String reason, String date, String lines) {
        return "{\"supplierId\":" + supplierId + ",\"reason\":\"" + reason + "\",\"movementDate\":\"" + date
                + "\",\"reference\":\"Entrega\",\"lines\":" + lines + "}";
    }

    private String line(Product p, int q, String extra) {
        return "{\"productId\":" + p.getId() + ",\"quantity\":" + q + extra + "}";
    }

    private void post(String json, int expected) throws Exception {
        mockMvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post("/inventory/entries")
                .contentType(MediaType.APPLICATION_JSON).content(json)).andExpect(status().is(expected));
    }

    @Test
    void registersEntriesAndUpdatesStockAndPrices() throws Exception {
        String today = LocalDate.now().toString();
        mockMvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post("/inventory/entries")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body("PURCHASE", today, "[" + line(p1, 5, ",\"unitCost\":10,\"newSalePrice\":30")
                                + "," + line(p2, 3, ",\"unitCost\":8") + "]")))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.length()").value(2))
                .andExpect(jsonPath("$[0].direction").value("IN"));
        assertEquals(5, stock.getStock(p1.getId(), null));
        assertEquals(3, stock.getStock(p2.getId(), null));
        assertEquals(1, jdbc.queryForObject(
                "SELECT COUNT(*) FROM products WHERE id = " + p1.getId() + " AND current_sale_price = 30", Integer.class));
        assertEquals(1, jdbc.queryForObject("SELECT COUNT(*) FROM product_price_history WHERE batch_id IS NOT NULL", Integer.class));
    }

    @Test
    void failingLineRollsBackEverything() throws Exception {
        String today = LocalDate.now().toString();
        post(body("PURCHASE", today, "[" + line(p1, 5, ",\"unitCost\":10") + "," + line(p2, 3, "") + "]"), 400);
        assertEquals(0, stock.getStock(p1.getId(), null));
        assertEquals(0, jdbc.queryForObject("SELECT COUNT(*) FROM inventory_movements", Integer.class));
    }

    @Test
    void validationAndErrors() throws Exception {
        String today = LocalDate.now().toString();
        post(body("PURCHASE", today, "[" + line(p1, 0, ",\"unitCost\":1") + "]"), 400);
        post(body("PURCHASE", today, "[" + line(p1, -2, ",\"unitCost\":1") + "]"), 400);
        post(body("PURCHASE", today, "[]"), 400);
        post(body("REPAIR", today, "[" + line(p1, 1, ",\"unitCost\":1") + "]"), 400);
        post(body("PURCHASE", LocalDate.now().plusDays(1).toString(), "[" + line(p1, 1, ",\"unitCost\":1") + "]"), 400);
        post(body("PURCHASE", today, "[{\"productId\":" + UNKNOWN_ID + ",\"quantity\":1,\"unitCost\":1}]"), 404);
        post(body("PURCHASE", today, "[" + line(p1, 1, ",\"unitCost\":1,\"newSalePrice\":1,\"newCostPrice\":5") + "]"), 409);
        post(body("CUSTOMER_RETURN", "2026-01-05", "[" + line(p1, 2, "") + "]"), 201);
        assertEquals(2, stock.getStock(p1.getId(), null));
    }

    private void exit(String reason, String date, String lines, int expected) throws Exception {
        mockMvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post("/inventory/exits")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"supplierId\":" + supplierId + ",\"reason\":\"" + reason + "\",\"movementDate\":\"" + date
                        + "\",\"lines\":" + lines + "}")).andExpect(status().is(expected));
    }

    @Test
    void exitsUpdateStockAndValidateBalance() throws Exception {
        String today = LocalDate.now().toString();
        post(body("PURCHASE", "2026-01-01", "[" + line(p1, 10, ",\"unitCost\":5") + "]"), 201);

        mockMvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post("/inventory/exits")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"supplierId\":" + supplierId + ",\"reason\":\"REPAIR\",\"movementDate\":\"2026-02-01\",\"lines\":["
                                + line(p1, 4, "") + "]}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$[0].previousStock").value(10))
                .andExpect(jsonPath("$[0].currentStock").value(6))
                .andExpect(jsonPath("$[0].movement.direction").value("OUT"));
        assertEquals(6, stock.getStock(p1.getId(), null));

        exit("REPAIR", today, "[" + line(p1, 7, "") + "]", 400);
        // past exit that would break the balance already reached on 2026-02-01 (10-4=6; 10-3=7 ok, then 7-4=3 ok; 10-7 then -4 < 0)
        exit("SUPPLIER_RETURN", "2026-01-15", "[" + line(p1, 7, "") + "]", 400);
        exit("SUPPLIER_RETURN", "2026-01-15", "[" + line(p1, 6, "") + "]", 201);
        assertEquals(0, stock.getStock(p1.getId(), null));
    }

    @Test
    void failingLineRollsBackAllExits() throws Exception {
        post(body("PURCHASE", "2026-01-01", "[" + line(p1, 5, ",\"unitCost\":5") + "]"), 201);
        exit("REPAIR", "2026-02-01", "[" + line(p1, 2, "") + "," + line(p2, 1, "") + "]", 400);
        assertEquals(5, stock.getStock(p1.getId(), null));
        exit("PURCHASE", "2026-02-01", "[" + line(p1, 1, "") + "]", 400);
        exit("REPAIR", "2026-02-01", "[" + line(p1, 0, "") + "]", 400);
        exit("REPAIR", "2026-02-01", "[{\"productId\":" + UNKNOWN_ID + ",\"quantity\":1}]", 404);
    }

    @Test
    void relatedMovementLinksRepairToEntry() throws Exception {
        post(body("PURCHASE", "2026-01-01", "[" + line(p1, 5, ",\"unitCost\":5") + "]"), 201);
        Long entryId = jdbc.queryForObject("SELECT id FROM inventory_movements LIMIT 1", Long.class);
        exit("REPAIR", "2026-02-01", "[{\"productId\":" + p1.getId() + ",\"quantity\":1,\"relatedMovementId\":" + entryId + "}]", 201);
        exit("REPAIR", "2026-02-01", "[{\"productId\":" + p1.getId() + ",\"quantity\":1,\"relatedMovementId\":" + UNKNOWN_ID + "}]", 400);
    }

    @Test
    void repeatedProductInOneRequestIsRejected() throws Exception {
        String today = LocalDate.now().toString();
        post(body("PURCHASE", today, "[" + line(p1, 1, ",\"unitCost\":1") + "," + line(p1, 2, ",\"unitCost\":1") + "]"), 400);
        assertEquals(0, jdbc.queryForObject("SELECT COUNT(*) FROM inventory_movements", Integer.class));
        post(body("PURCHASE", "2026-01-01", "[" + line(p1, 5, ",\"unitCost\":1") + "]"), 201);
        exit("REPAIR", "2026-02-01", "[" + line(p1, 1, "") + "," + line(p1, 1, "") + "]", 400);
        assertEquals(5, stock.getStock(p1.getId(), null));
    }
}
