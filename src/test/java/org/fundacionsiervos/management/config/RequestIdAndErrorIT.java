package org.fundacionsiervos.management.config;

import org.fundacionsiervos.management.support.AbstractIntegrationTest;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;

import static org.hamcrest.Matchers.hasLength;
import static org.hamcrest.Matchers.not;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class RequestIdAndErrorIT extends AbstractIntegrationTest {
    private static final String HEADER = RequestIdFilter.REQUEST_ID_HEADER;

    @Test
    void generatesARequestIdWhenNoneIsSent() throws Exception {
        mockMvc.perform(get("/suppliers"))
                .andExpect(status().isOk())
                .andExpect(header().string(HEADER, not(hasLength(0))));
    }

    @Test
    void echoesAValidIncomingRequestId() throws Exception {
        mockMvc.perform(get("/suppliers").header(HEADER, "abc-123"))
                .andExpect(header().string(HEADER, "abc-123"));
    }

    @Test
    void replacesAnUnsafeIncomingRequestId() throws Exception {
        mockMvc.perform(get("/suppliers").header(HEADER, "bad id\twith spaces"))
                .andExpect(header().string(HEADER, not("bad id\twith spaces")));
    }

    @Test
    void frameworkClientErrorsKeepTheirStatus() throws Exception {
        mockMvc.perform(post("/suppliers").contentType(MediaType.APPLICATION_JSON).content("{not json"))
                .andExpect(status().isBadRequest());
        mockMvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete("/suppliers"))
                .andExpect(status().isMethodNotAllowed());
    }
}
