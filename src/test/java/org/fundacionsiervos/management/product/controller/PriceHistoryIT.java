package org.fundacionsiervos.management.product.controller;

import org.fundacionsiervos.management.product.entity.Product;
import org.fundacionsiervos.management.support.AbstractIntegrationTest;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;

import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class PriceHistoryIT extends AbstractIntegrationTest {
    private static final String JSON = MediaType.APPLICATION_JSON_VALUE;
    private static final String HISTORY_URL = "/products/{id}/price-history";

    private Long supplierId;
    private Long categoryId;

    @BeforeEach
    void setUp() {
        var category = saveCategory("01");
        var link = link(saveSupplier("PR05"), category);
        supplierId = link.supplier().getId();
        categoryId = category.getId();
    }

    private Long createProduct() throws Exception {
        String body = mockMvc.perform(post("/products").contentType(JSON).content("{\"name\":\"Bandera\",\"supplierId\":"
                        + supplierId + ",\"categoryId\":" + categoryId
                        + ",\"acquisitionType\":\"GYE_COMPRADA\",\"salePrice\":15,\"costPrice\":10}"))
                .andExpect(status().isCreated()).andReturn().getResponse().getContentAsString();
        return Long.valueOf(body.replaceAll("^\\{\"id\":(\\d+).*", "$1"));
    }

    private void changePrices(String json) throws Exception {
        mockMvc.perform(patch("/products/prices").contentType(JSON).content("{\"supplierId\":" + supplierId
                + ",\"categoryId\":" + categoryId + ",\"productCode\":\"1\"," + json + "}")).andExpect(status().isOk());
    }

    @Test
    void newestFirstWithTheInitialRecordLast() throws Exception {
        Long id = createProduct();
        changePrices("\"newSalePrice\":20");
        changePrices("\"newSalePrice\":30,\"newCostPrice\":12");

        mockMvc.perform(get(HISTORY_URL, id))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(3)))
                .andExpect(jsonPath("$[0].newPrice").value(30.0))
                .andExpect(jsonPath("$[0].previousPrice").value(20.0))
                .andExpect(jsonPath("$[0].newCost").value(12.0))
                .andExpect(jsonPath("$[0].previousCost").value(10.0))
                .andExpect(jsonPath("$[0].utility").value(18.0))
                .andExpect(jsonPath("$[0].initial").value(false))
                .andExpect(jsonPath("$[0].batchId").isNotEmpty())
                .andExpect(jsonPath("$[1].newPrice").value(20.0))
                .andExpect(jsonPath("$[2].initial").value(true))
                .andExpect(jsonPath("$[2].batchId").doesNotExist())
                .andExpect(jsonPath("$[2].previousPrice").value(15.0))
                .andExpect(jsonPath("$[2].newPrice").value(15.0));
    }

    @Test
    void aGroupChangeSharesTheBatchIdAcrossVariants() throws Exception {
        Long first = createProduct();
        mockMvc.perform(post("/products/variants").contentType(JSON).content("{\"supplierId\":" + supplierId
                + ",\"categoryId\":" + categoryId + ",\"productCode\":\"1\",\"variant\":\"Roja\"}"))
                .andExpect(status().isCreated());
        Long second = productRepository.findAll().stream().map(Product::getId).filter(i -> !i.equals(first)).findFirst().orElseThrow();
        changePrices("\"newSalePrice\":40");

        String a = mockMvc.perform(get(HISTORY_URL, first)).andReturn().getResponse().getContentAsString();
        String b = mockMvc.perform(get(HISTORY_URL, second)).andReturn().getResponse().getContentAsString();
        String batchA = a.replaceAll("(?s).*?\"batchId\":\"([^\"]+)\".*", "$1");
        String batchB = b.replaceAll("(?s).*?\"batchId\":\"([^\"]+)\".*", "$1");
        org.junit.jupiter.api.Assertions.assertEquals(batchA, batchB);
    }

    @Test
    void aProductWithoutRecordsReturnsAnEmptyList() throws Exception {
        Product p = saveProduct(link(saveSupplier("PR06"), saveCategory("02")), "01", null);

        mockMvc.perform(get(HISTORY_URL, p.getId()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(0)));
    }

    @Test
    void anUnknownProductIs404() throws Exception {
        mockMvc.perform(get(HISTORY_URL, UNKNOWN_ID))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.message").isNotEmpty());
    }
}
