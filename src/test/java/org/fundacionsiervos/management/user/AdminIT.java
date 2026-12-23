package org.fundacionsiervos.management.user;

import org.fundacionsiervos.management.support.AbstractIntegrationTest;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithMockUser;

import java.time.LocalDate;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class AdminIT extends AbstractIntegrationTest {
    private static final String JSON = MediaType.APPLICATION_JSON_VALUE;
    private static final String USER = "{\"username\":\"juan\",\"fullName\":\"Juan\",\"password\":\"secret1\",\"role\":\"USER\"}";

    @Test
    void onlyAdministratorsManageUsersAndSeeTheHistory() throws Exception {
        String today = LocalDate.now().toString();
        mockMvc.perform(get("/users")).andExpect(status().isForbidden()).andExpect(jsonPath("$.message").isNotEmpty());
        mockMvc.perform(get("/changes").param("from", today).param("to", today)).andExpect(status().isForbidden());
    }

    @Test
    @WithMockUser(username = "jefa", roles = "ADMIN")
    void createsAndDeactivatesUsersAndKeepsWhoChangedWhat() throws Exception {
        mockMvc.perform(post("/users").contentType(JSON).content(USER)).andExpect(status().isCreated())
                .andExpect(jsonPath("$.role").value("USER"));
        mockMvc.perform(post("/users").contentType(JSON).content(USER)).andExpect(status().isConflict());
        Long id = jdbc.queryForObject("SELECT id FROM app_users", Long.class);
        mockMvc.perform(put("/users/{id}", id).contentType(JSON)
                        .content("{\"fullName\":\"Juan Vera\",\"role\":\"USER\",\"active\":false}"))
                .andExpect(status().isOk());

        mockMvc.perform(post("/customers").contentType(JSON).content("{\"name\":\"Ana\"}")).andExpect(status().isCreated());
        Long customer = jdbc.queryForObject("SELECT id FROM customers", Long.class);
        mockMvc.perform(put("/customers/{id}", customer).contentType(JSON).content("{\"name\":\"Ana Ruiz\"}"))
                .andExpect(status().isOk());

        String today = LocalDate.now().toString();
        mockMvc.perform(get("/changes").param("from", today).param("to", today))
                .andExpect(jsonPath("$[0].field").value("Nombre"))
                .andExpect(jsonPath("$[0].oldValue").value("Ana"))
                .andExpect(jsonPath("$[0].newValue").value("Ana Ruiz"))
                .andExpect(jsonPath("$[0].changedBy").value("jefa"));
    }

    @Test
    void aDeactivatedUserCannotContinueNorLogIn() throws Exception {
        jdbc.update("INSERT INTO app_users (username, full_name, password_hash, created_at, role, active) "
                + "VALUES (?, 'Tester', 'x', NOW(6), 'USER', FALSE)", TEST_USERNAME);
        mockMvc.perform(get("/suppliers")).andExpect(status().isUnauthorized());
    }
}
