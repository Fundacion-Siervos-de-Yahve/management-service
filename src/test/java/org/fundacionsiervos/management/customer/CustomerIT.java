package org.fundacionsiervos.management.customer;

import org.fundacionsiervos.management.support.AbstractIntegrationTest;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;

import static org.hamcrest.Matchers.contains;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class CustomerIT extends AbstractIntegrationTest {
    private static final String JSON = MediaType.APPLICATION_JSON_VALUE;

    private void create(String body) throws Exception {
        mockMvc.perform(post("/customers").contentType(JSON).content(body)).andExpect(status().isCreated());
    }

    @Test
    void onlyTheNameIsRequiredAndCodesAreSequential() throws Exception {
        create("{\"name\":\" Zoila \"}");
        create("{\"name\":\"Ana\",\"nationalId\":\"\",\"email\":\"ana@mail.com\"}");

        mockMvc.perform(get("/customers"))
                .andExpect(jsonPath("$[*].name", contains("Ana", "Zoila")))
                .andExpect(jsonPath("$[*].code", contains(2, 1)));
    }

    @Test
    void theNationalIdIsUnique() throws Exception {
        create("{\"name\":\"Ana\",\"nationalId\":\"0912345678\"}");

        mockMvc.perform(post("/customers").contentType(JSON).content("{\"name\":\"Otra\",\"nationalId\":\"0912345678\"}"))
                .andExpect(status().isConflict());
    }

    @Test
    void updateKeepsItsOwnNationalIdAndUnknownIs404() throws Exception {
        create("{\"name\":\"Ana\",\"nationalId\":\"0912345678\"}");
        Long id = jdbc.queryForObject("SELECT id FROM customers", Long.class);

        mockMvc.perform(put("/customers/{id}", id).contentType(JSON).content("{\"name\":\"Ana M\",\"nationalId\":\"0912345678\"}"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.name").value("Ana M"));
        mockMvc.perform(get("/customers/{id}", UNKNOWN_ID)).andExpect(status().isNotFound());
        mockMvc.perform(post("/customers").contentType(JSON).content("{\"name\":\"\",\"nationalId\":\"12\"}"))
                .andExpect(status().isBadRequest());
    }
}
