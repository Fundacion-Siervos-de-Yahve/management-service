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

class ValuationIT extends AbstractIntegrationTest {
    private static final String VALUATION_URL = "/inventory/valuation";
    private static final String KARDEX_URL = "/inventory/kardex/products/{id}";
    private static final String FAR_FUTURE = "2999-01-01";

    @Autowired StockService stock;
    Product flag, consigned, other;
    Long supplier1, supplier2;

    @BeforeEach
    void setUp() throws Exception {
        var l1 = link(saveSupplier("PR21"), saveCategory("01"));
        var l2 = link(saveSupplier("PR22"), l1.category());
        supplier1 = l1.supplier().getId();
        supplier2 = l2.supplier().getId();
        flag = saveProduct(l1, "01", "Roja");
        consigned = saveProduct(l1, "02", null, AcquisitionType.GYE_CONSIGNACION);
        other = saveProduct(l2, "01", null);

        move(supplier1, "entries", flag, "PURCHASE", "2026-08-01", 10, "5");
        move(supplier1, "entries", flag, "PURCHASE", "2026-08-02", 10, "6");
        move(supplier1, "exits", flag, "REPAIR", "2026-08-03", 12, null);
        move(supplier1, "entries", consigned, "CONSIGNMENT", "2026-08-01", 4, "50");
        move(supplier2, "entries", other, "PURCHASE", "2026-08-01", 3, "2");
    }

    private void move(Long supplierId, String kind, Product p, String reason, String date, int q, String cost) throws Exception {
        String costJson = cost == null ? "" : ",\"unitCost\":" + cost;
        mockMvc.perform(post("/inventory/" + kind).contentType(MediaType.APPLICATION_JSON)
                .content("{\"supplierId\":" + supplierId + ",\"reason\":\"" + reason + "\",\"movementDate\":\"" + date
                        + "\",\"lines\":[{\"productId\":" + p.getId() + ",\"quantity\":" + q + costJson + "}]}"))
                .andExpect(status().isCreated());
    }

    @Test
    void valuesByProductSupplierAndModality() throws Exception {
        mockMvc.perform(get(VALUATION_URL).param("date", FAR_FUTURE))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.suppliers.length()").value(2))
                .andExpect(jsonPath("$.suppliers[0].supplierCode").value("PR21"))
                .andExpect(jsonPath("$.suppliers[0].products[?(@.variant=='Roja')].quantity").value(8))
                .andExpect(jsonPath("$.suppliers[0].products[?(@.variant=='Roja')].value").value(48.0))
                .andExpect(jsonPath("$.suppliers[0].totalValue").value(248.0))
                .andExpect(jsonPath("$.suppliers[1].totalValue").value(6.0))
                .andExpect(jsonPath("$.totalValue").value(254.0))
                .andExpect(jsonPath("$.totalQuantity").value(15))
                .andExpect(jsonPath("$.byAcquisitionType.GYE_COMPRADA.value").value(54.0))
                .andExpect(jsonPath("$.byAcquisitionType.GYE_CONSIGNACION.value").value(200.0));
    }

    @Test
    void cutOffDateAndFilters() throws Exception {
        mockMvc.perform(get(VALUATION_URL).param("date", "2026-08-02").param("supplierId", supplier1.toString())
                        .param("acquisitionType", "GYE_COMPRADA"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.suppliers.length()").value(1))
                .andExpect(jsonPath("$.suppliers[0].totalQuantity").value(20))
                .andExpect(jsonPath("$.suppliers[0].totalValue").value(110.0));
    }

    @Test
    void quantitiesMatchTheStockAndDefaultDateIsToday() throws Exception {
        mockMvc.perform(get(VALUATION_URL))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.asOf").value(java.time.LocalDate.now().toString()))
                .andExpect(jsonPath("$.suppliers[0].products[?(@.variant=='Roja')].quantity")
                        .value(stock.getStock(flag.getId(), null)));
    }

    @Test
    void kardexShowsPepsCostsAndBalanceValue() throws Exception {
        mockMvc.perform(get(KARDEX_URL, flag.getId()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.movements[0].effectiveUnitCost").value(5.0))
                .andExpect(jsonPath("$.movements[0].totalCost").value(50.0))
                .andExpect(jsonPath("$.movements[0].balanceValue").value(50.0))
                .andExpect(jsonPath("$.movements[1].balanceValue").value(110.0))
                .andExpect(jsonPath("$.movements[2].direction").value("OUT"))
                .andExpect(jsonPath("$.movements[2].totalCost").value(62.0))
                .andExpect(jsonPath("$.movements[2].consumptions.length()").value(2))
                .andExpect(jsonPath("$.movements[2].consumptions[0].quantity").value(10))
                .andExpect(jsonPath("$.movements[2].consumptions[0].unitCost").value(5.0))
                .andExpect(jsonPath("$.movements[2].balance").value(8))
                .andExpect(jsonPath("$.movements[2].balanceValue").value(48.0))
                .andExpect(jsonPath("$.finalBalance").value(8))
                .andExpect(jsonPath("$.finalValue").value(48.0));
    }

    @Test
    void kardexFinalValueMatchesTheValuation() throws Exception {
        mockMvc.perform(get(KARDEX_URL, flag.getId())).andExpect(jsonPath("$.finalValue").value(48.0));
        mockMvc.perform(get(VALUATION_URL).param("date", FAR_FUTURE).param("supplierId", supplier1.toString()))
                .andExpect(jsonPath("$.suppliers[0].products[?(@.variant=='Roja')].value").value(48.0));
        assertEquals(8, stock.getStock(flag.getId(), null));
    }

    @Test
    void pastDatedEntryRecalculatesLaterExits() throws Exception {
        move(supplier1, "entries", flag, "PURCHASE", "2026-08-02", 10, "4");
        // lots by date/id: 10@5 (08-01), 10@6 (08-02), 10@4 (08-02); exit of 12 consumes 10@5 + 2@6
        mockMvc.perform(get(KARDEX_URL, flag.getId()))
                .andExpect(jsonPath("$.movements[?(@.direction=='OUT')].totalCost").value(62.0))
                .andExpect(jsonPath("$.finalValue").value(88.0));
    }

    @Test
    void invalidDateIs400() throws Exception {
        mockMvc.perform(get(VALUATION_URL).param("date", "31-08-2026")).andExpect(status().isBadRequest());
    }
}
