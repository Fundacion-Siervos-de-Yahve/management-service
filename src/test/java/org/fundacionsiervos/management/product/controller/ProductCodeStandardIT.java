package org.fundacionsiervos.management.product.controller;

import org.fundacionsiervos.management.category.entity.Category;
import org.fundacionsiervos.management.product.entity.Product;
import org.fundacionsiervos.management.support.AbstractIntegrationTest;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;

import static org.hamcrest.Matchers.hasItem;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** Full article code = supplier number (without PR) + category code + number, sequential per supplier and category. */
class ProductCodeStandardIT extends AbstractIntegrationTest {
    private static final String JSON = MediaType.APPLICATION_JSON_VALUE;

    private Long supplierId;
    private Category cat1;
    private Category cat2;
    private Link inCat1;

    @BeforeEach
    void setUp() {
        cat1 = saveCategory("01");
        cat2 = saveCategory("02");
        var supplier = saveSupplier("PR21");
        supplierId = supplier.getId();
        inCat1 = link(supplier, cat1);
    }

    private String newProduct(Category category) {
        return "{\"name\":\"Bandera " + category.getCode() + "\",\"supplierId\":" + supplierId + ",\"categoryId\":" + category.getId()
                + ",\"acquisitionType\":\"GYE_COMPRADA\",\"salePrice\":15,\"costPrice\":10}";
    }

    @Test
    void thePr01ExampleFromTheBusinessRule() throws Exception {
        saveProduct(inCat1, "01", null);   // PR010101 already exists

        mockMvc.perform(post("/products").contentType(JSON).content(newProduct(cat2)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.code").value("01"))
                .andExpect(jsonPath("$.fullCode").value("210201"));

        mockMvc.perform(post("/products").contentType(JSON).content(newProduct(cat1)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.fullCode").value("210102"));
    }

    @Test
    void sequencesAreIndependentPerSupplierAndCategory() throws Exception {
        var other = saveSupplier("PR22");
        saveProduct(inCat1, "01", null);
        saveProduct(inCat1, "02", null);

        String body = "{\"name\":\"Bandera\",\"supplierId\":" + other.getId() + ",\"categoryId\":" + cat1.getId()
                + ",\"acquisitionType\":\"GYE_COMPRADA\",\"salePrice\":15,\"costPrice\":10}";
        mockMvc.perform(post("/products").contentType(JSON).content(body))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.fullCode").value("220101"));
    }

    @Test
    void anExplicitCodeAlreadyUsedInThatCategoryIs409ButFreeInAnotherCategory() throws Exception {
        saveProduct(inCat1, "07", null);
        String withCode = newProduct(cat1).replace("{", "{\"code\":\"7\",");

        mockMvc.perform(post("/products").contentType(JSON).content(withCode)).andExpect(status().isConflict());
        mockMvc.perform(post("/products").contentType(JSON).content(withCode.replace("\"categoryId\":" + cat1.getId(),
                        "\"categoryId\":" + cat2.getId())))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.fullCode").value("210207"));
    }

    @Test
    void variantsAndPriceChangesIdentifyTheGroupWithItsCategory() throws Exception {
        Product base = saveProduct(inCat1, "01", null);
        saveProduct(link(inCat1.supplier(), cat2), "01", null);

        mockMvc.perform(post("/products/variants").contentType(JSON).content("{\"supplierId\":" + supplierId
                        + ",\"categoryId\":" + cat2.getId() + ",\"productCode\":\"1\",\"variant\":\"Roja\"}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.fullCode").value("210201"))
                .andExpect(jsonPath("$.category.code").value("02"));

        mockMvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch("/products/prices")
                        .contentType(JSON).content("{\"supplierId\":" + supplierId + ",\"categoryId\":" + cat1.getId()
                                + ",\"productCode\":\"1\",\"newSalePrice\":30}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].id").value(base.getId()));
    }

    @Test
    void everyListExposesTheFullCode() throws Exception {
        Product p = saveProduct(inCat1, "03", null);

        mockMvc.perform(get("/products")).andExpect(jsonPath("$[*].fullCode", hasItem("210103")));
        mockMvc.perform(get("/products/{id}", p.getId())).andExpect(jsonPath("$.fullCode").value("210103"));
        mockMvc.perform(get("/inventory/stock/products/{id}", p.getId()))
                .andExpect(jsonPath("$.fullCode").value("210103"))
                .andExpect(jsonPath("$.categoryCode").value("01"));
        mockMvc.perform(get("/inventory/kardex/products/{id}", p.getId()))
                .andExpect(jsonPath("$.fullCode").value("210103"));
        mockMvc.perform(get("/inventory/stock/as-of"))
                .andExpect(jsonPath("$.suppliers[0].products[0].fullCode").value("210103"))
                .andExpect(jsonPath("$.suppliers[0].products[0].categoryCode").value("01"));
    }

    @Test
    void valuationExposesTheFullCode() throws Exception {
        Product p = saveProduct(inCat1, "03", null);
        mockMvc.perform(post("/inventory/entries").contentType(JSON).content("{\"supplierId\":" + supplierId
                        + ",\"reason\":\"PURCHASE\",\"movementDate\":\"2026-01-01\",\"lines\":[{\"productId\":"
                        + p.getId() + ",\"quantity\":2,\"unitCost\":5}]}"))
                .andExpect(status().isCreated());

        mockMvc.perform(get("/inventory/valuation"))
                .andExpect(jsonPath("$.suppliers[0].products[0].fullCode").value("210103"))
                .andExpect(jsonPath("$.suppliers[0].products[0].categoryCode").value("01"));
    }
}
