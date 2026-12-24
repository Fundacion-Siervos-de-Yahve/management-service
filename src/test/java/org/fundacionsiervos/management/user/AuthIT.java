package org.fundacionsiervos.management.user;

import org.fundacionsiervos.management.support.AbstractIntegrationTest;
import org.fundacionsiervos.management.user.entity.AppUser;
import org.fundacionsiervos.management.user.repository.AppUserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.test.context.TestSecurityContextHolder;

import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class AuthIT extends AbstractIntegrationTest {
    private static final String PASSWORD = "correct-password";

    @Autowired
    private AppUserRepository userRepository;
    @Autowired
    private PasswordEncoder passwordEncoder;

    @BeforeEach
    void createUser() {
        // These tests log in for real: the mock user of the other tests is removed.
        TestSecurityContextHolder.clearContext();
        userRepository.save(new AppUser("maria", "María Pérez", passwordEncoder.encode(PASSWORD), LocalDateTime.now()));
    }

    private String credentials(String password) {
        return "{\"username\":\"maria\",\"password\":\"" + password + "\"}";
    }

    @Test
    void endpointsNeedAUser() throws Exception {
        mockMvc.perform(get("/suppliers")).andExpect(status().isUnauthorized()).andExpect(jsonPath("$.message").isNotEmpty());
        mockMvc.perform(get("/reports/quito").param("period", "2026-01")).andExpect(status().isUnauthorized());
    }

    @Test
    void loginOpensASessionAndLogoutClosesIt() throws Exception {
        MockHttpSession session = new MockHttpSession();
        String idBefore = session.getId();
        mockMvc.perform(post("/auth/login").session(session).contentType(MediaType.APPLICATION_JSON).content(credentials(PASSWORD)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.fullName").value("María Pérez"));
        assertNotEquals(idBefore, session.getId());

        mockMvc.perform(get("/auth/me").session(session)).andExpect(jsonPath("$.username").value("maria"));
        mockMvc.perform(get("/suppliers").session(session)).andExpect(status().isOk());
        mockMvc.perform(post("/auth/logout").session(session)).andExpect(status().isNoContent());
        mockMvc.perform(get("/suppliers").session(session)).andExpect(status().isUnauthorized());
    }

    @Test
    void wrongPasswordIsRejected() throws Exception {
        mockMvc.perform(post("/auth/login").contentType(MediaType.APPLICATION_JSON).content(credentials("wrong")))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.message").value("El usuario o la contraseña no son correctos"));
    }

    @Test
    void aUserChangesTheirOwnPasswordKnowingTheCurrentOne() throws Exception {
        MockHttpSession session = new MockHttpSession();
        mockMvc.perform(post("/auth/login").session(session).contentType(MediaType.APPLICATION_JSON).content(credentials(PASSWORD)))
                .andExpect(status().isOk());

        mockMvc.perform(put("/auth/password").session(session).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"currentPassword\":\"wrong\",\"password\":\"new-password\"}"))
                .andExpect(status().isConflict());
        mockMvc.perform(put("/auth/password").session(session).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"currentPassword\":\"" + PASSWORD + "\",\"password\":\"new-password\"}"))
                .andExpect(status().isNoContent());

        mockMvc.perform(post("/auth/login").contentType(MediaType.APPLICATION_JSON).content(credentials(PASSWORD)))
                .andExpect(status().isUnauthorized());
        mockMvc.perform(post("/auth/login").contentType(MediaType.APPLICATION_JSON).content(credentials("new-password")))
                .andExpect(status().isOk());
    }
}
