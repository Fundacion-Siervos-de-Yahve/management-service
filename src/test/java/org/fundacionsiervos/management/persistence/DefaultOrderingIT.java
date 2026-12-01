package org.fundacionsiervos.management.persistence;

import org.fundacionsiervos.management.support.AbstractIntegrationTest;
import org.junit.jupiter.api.Test;

import static org.hamcrest.Matchers.contains;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class DefaultOrderingIT extends AbstractIntegrationTest {

    @Test
    void suppliersAndCategoriesComeOrderedByCode() throws Exception {
        saveSupplier("PR100");
        saveSupplier("PR11");
        saveSupplier("PR05");
        saveSupplier("PR02");
        saveCategory("100");
        saveCategory("10");
        saveCategory("07");
        saveCategory("04");

        mockMvc.perform(get("/suppliers"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[*].code", contains("PR01", "PR02", "PR05", "PR11", "PR100")));
        mockMvc.perform(get("/categories"))
                .andExpect(jsonPath("$[*].code", contains("03", "04", "07", "10", "100")));
    }

    @Test
    void productsComeOrderedBySupplierCategoryCodeAndVariant() throws Exception {
        var cat1 = saveCategory("01");
        var cat2 = saveCategory("02");
        var s5 = saveSupplier("PR05");
        var s2 = saveSupplier("PR02");
        saveProduct(link(s5, cat1), "01", null);
        saveProduct(link(s2, cat2), "01", null);
        saveProduct(link(s2, cat1), "10", "Roja");
        saveProduct(link(s2, cat1), "10", "Azul");
        saveProduct(link(s2, cat1), "09", null);
        saveProduct(link(s2, cat1), "100", null);

        // supplier, then category, then numeric code (09, 10, 100), then variant
        mockMvc.perform(get("/products"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[*].supplier.code", contains("PR02", "PR02", "PR02", "PR02", "PR02", "PR05")))
                .andExpect(jsonPath("$[*].code", contains("09", "10", "10", "100", "01", "01")))
                .andExpect(jsonPath("$[*].variant", contains(null, "Azul", "Roja", null, null, null)));
    }

    @Test
    void supplierProductsAndSearchHaveAnExplicitOrder() throws Exception {
        var cat1 = saveCategory("01");
        var cat2 = saveCategory("02");
        var s = saveSupplier("PR12");
        var other = saveSupplier("PR05");
        var b = saveProduct(link(s, cat2), "01", null);
        var a = saveProduct(link(s, cat1), "05", null);
        var c = saveProduct(link(other, cat1), "01", null);
        jdbc.update("UPDATE products SET name = 'Cruz' WHERE id IN (?, ?, ?)", a.getId(), b.getId(), c.getId());

        mockMvc.perform(get("/suppliers/{id}/products", s.getId()))
                .andExpect(jsonPath("$[*].category.code", contains("01", "02")));
        mockMvc.perform(get("/products").param("name", "cruz"))
                .andExpect(jsonPath("$[*].supplier.code", contains("PR05", "PR12", "PR12")))
                .andExpect(jsonPath("$[*].category.code", contains("01", "01", "02")));
    }
}
