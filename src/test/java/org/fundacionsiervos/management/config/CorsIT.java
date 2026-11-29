package org.fundacionsiervos.management.config;

import org.fundacionsiervos.management.support.AbstractIntegrationTest;
import org.junit.jupiter.api.Test;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.options;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class CorsIT extends AbstractIntegrationTest {
    private static final String ALLOWED_ORIGIN = "http://localhost:4200";
    private static final String FOREIGN_ORIGIN = "http://evil.example.com";
    private static final String ORIGIN = "Origin";

    @Test
    void preflightFromAllowedOriginIsAccepted() throws Exception {
        mockMvc.perform(options("/products").header(ORIGIN, ALLOWED_ORIGIN)
                        .header("Access-Control-Request-Method", "POST")
                        .header("Access-Control-Request-Headers", "content-type"))
                .andExpect(status().isOk())
                .andExpect(header().string("Access-Control-Allow-Origin", ALLOWED_ORIGIN));
    }

    @Test
    void simpleRequestFromAllowedOriginGetsTheHeader() throws Exception {
        mockMvc.perform(get("/suppliers").header(ORIGIN, ALLOWED_ORIGIN))
                .andExpect(status().isOk())
                .andExpect(header().string("Access-Control-Allow-Origin", ALLOWED_ORIGIN));
    }

    @Test
    void foreignOriginIsRejected() throws Exception {
        mockMvc.perform(get("/suppliers").header(ORIGIN, FOREIGN_ORIGIN))
                .andExpect(status().isForbidden());
    }
}
