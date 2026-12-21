package com.sneha.jobapplicationtracker.security;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.context.WebApplicationContext;

import java.util.UUID;

import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

// Three wrong passwords lock that email (from that address) for a while.
@SpringBootTest(properties = "app.rate-limit.login-max-failures=3")
@Transactional
class AuthRateLimitIntegrationTest {

    private static final String PASSWORD = "correct horse battery";
    private static final String WRONG = "definitely the wrong one";

    @Autowired
    private WebApplicationContext context;

    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders
                .webAppContextSetup(context)
                .apply(springSecurity())
                .build();
    }

    @Test
    void tooManyWrongPasswordsBlockLoginEvenWithTheRightPassword() throws Exception {
        String email = registerNewUser();

        for (int i = 0; i < 3; i++) {
            login(email, WRONG).andExpect(status().isUnauthorized());
        }

        login(email, WRONG)
                .andExpect(status().isTooManyRequests())
                .andExpect(header().exists("Retry-After"))
                .andExpect(jsonPath("$.error").isNotEmpty());

        login(email, PASSWORD).andExpect(status().isTooManyRequests());
    }

    @Test
    void aSuccessfulLoginResetsTheCounter() throws Exception {
        String email = registerNewUser();

        login(email, WRONG).andExpect(status().isUnauthorized());
        login(email, WRONG).andExpect(status().isUnauthorized());
        login(email, PASSWORD).andExpect(status().isOk());

        // Two more failures are allowed again, not blocked.
        login(email, WRONG).andExpect(status().isUnauthorized());
        login(email, WRONG).andExpect(status().isUnauthorized());
    }

    @Test
    void theBlockOnlyAffectsTheEmailThatWasGuessed() throws Exception {
        String guessed = registerNewUser();
        String other = registerNewUser();

        for (int i = 0; i < 3; i++) {
            login(guessed, WRONG).andExpect(status().isUnauthorized());
        }

        login(guessed, PASSWORD).andExpect(status().isTooManyRequests());
        login(other, PASSWORD).andExpect(status().isOk());
    }

    // ---------- helpers ----------

    private String registerNewUser() throws Exception {
        String email = "limit-" + UUID.randomUUID().toString().substring(0, 8)
                + "@example.com";

        mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body(email, PASSWORD)))
                .andExpect(status().isCreated());

        return email;
    }

    private org.springframework.test.web.servlet.ResultActions login(
            String email, String password) throws Exception {
        return mockMvc.perform(post("/api/auth/login")
                .contentType(MediaType.APPLICATION_JSON)
                .content(body(email, password)));
    }

    private static String body(String email, String password) {
        return "{\"email\":\"" + email + "\",\"password\":\"" + password + "\"}";
    }
}
