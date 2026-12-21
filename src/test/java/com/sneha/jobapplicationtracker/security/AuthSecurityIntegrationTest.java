
package com.sneha.jobapplicationtracker.security;

import com.jayway.jsonpath.JsonPath;

import com.sneha.jobapplicationtracker.entity.User;
import com.sneha.jobapplicationtracker.repository.UserRepository;
import com.sneha.jobapplicationtracker.repository.RefreshTokenRepository;

import jakarta.persistence.EntityManager;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.context.WebApplicationContext;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.time.temporal.ChronoUnit;
import java.util.Base64;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

// Runs the real security rules against an H2 database.
@SpringBootTest
@Transactional
class AuthSecurityIntegrationTest {

    private static final String PASSWORD = "correct horse battery";

    @Autowired
    private WebApplicationContext context;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private RefreshTokenRepository refreshTokenRepository;

    @Autowired
    private EntityManager entityManager;

    @Value("${app.jwt.secret}")
    private String secret;

    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders
                .webAppContextSetup(context)
                .apply(springSecurity())
                .build();
    }

    private static String credentials(String email, String password) {
        return "{\"email\":\"" + email + "\",\"password\":\"" + password + "\"}";
    }

    private ResultActions register(String email, String password) throws Exception {
        return mockMvc.perform(post("/api/auth/register")
                .contentType(MediaType.APPLICATION_JSON)
                .content(credentials(email, password)));
    }

    private ResultActions login(String email, String password) throws Exception {
        return mockMvc.perform(post("/api/auth/login")
                .contentType(MediaType.APPLICATION_JSON)
                .content(credentials(email, password)));
    }

    private String registerAndGetToken(String email) throws Exception {
        MvcResult result = register(email, PASSWORD)
                .andExpect(status().isCreated())
                .andReturn();

        return JsonPath.read(result.getResponse().getContentAsString(), "$.token");
    }

    // ---------- no token ----------

    @Test
    void protectedEndpointsReturn401WithoutAToken() throws Exception {
        mockMvc.perform(get("/api/applications"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.error").exists());

        mockMvc.perform(get("/api/interviews"))
                .andExpect(status().isUnauthorized());

        mockMvc.perform(get("/api/analytics"))
                .andExpect(status().isUnauthorized());

        mockMvc.perform(get("/api/analytics/market"))
                .andExpect(status().isUnauthorized());

        mockMvc.perform(delete("/api/applications/1"))
                .andExpect(status().isUnauthorized());
    }

    // ---------- bad tokens ----------

    @Test
    void invalidTokenReturns401() throws Exception {
        mockMvc.perform(get("/api/applications")
                        .header("Authorization", "Bearer not.a.real.token"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void expiredTokenReturns401() throws Exception {
        String email = "expired@example.com";
        registerAndGetToken(email);
        User user = userRepository.findByEmail(email).orElseThrow();

        Clock twoHoursAgo = Clock.fixed(
                Instant.now().minus(2, ChronoUnit.HOURS), ZoneOffset.UTC);

        String expired = new JwtService(secret, 60, twoHoursAgo).generateToken(user);

        mockMvc.perform(get("/api/applications")
                        .header("Authorization", "Bearer " + expired))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void tokenSignedWithAnotherSecretReturns401() throws Exception {
        String email = "forged@example.com";
        registerAndGetToken(email);
        User user = userRepository.findByEmail(email).orElseThrow();

        // A different, valid-looking secret: 48 distinct bytes.
        byte[] other = new byte[48];
        for (int i = 0; i < other.length; i++) {
            other[i] = (byte) (i * 5 + 1);
        }

        String forged = new JwtService(
                Base64.getEncoder().encodeToString(other), 60).generateToken(user);

        mockMvc.perform(get("/api/applications")
                        .header("Authorization", "Bearer " + forged))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void tokenOfADeletedUserReturns401() throws Exception {
        String email = "deleted@example.com";
        String token = registerAndGetToken(email);

        User user = userRepository.findByEmail(email).orElseThrow();
        Long userId = user.getId();

        // Delete the user's dependent refresh tokens first.
        refreshTokenRepository.deleteAllForUser(userId);

        // Clear previously managed entities from the persistence context.
        entityManager.clear();

        // Delete the user and flush the deletion to the database.
        userRepository.deleteById(userId);
        userRepository.flush();

        // The old access token must no longer authenticate the deleted user.
        mockMvc.perform(get("/api/applications")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isUnauthorized());
    }

    // ---------- valid token ----------

    @Test
    void validTokenOpensProtectedEndpoints() throws Exception {
        String token = registerAndGetToken("valid@example.com");

        mockMvc.perform(get("/api/applications")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk());

        mockMvc.perform(get("/api/auth/me")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.email").value("valid@example.com"));
    }

    // ---------- registration ----------

    @Test
    void registrationNeverReturnsAPasswordOrHash() throws Exception {
        String body = register("private@example.com", PASSWORD)
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();

        assertFalse(body.toLowerCase().contains("password"));
        assertFalse(body.contains(PASSWORD));
        assertFalse(body.contains("$2"));
    }

    @Test
    void duplicateEmailReturns409EvenWithDifferentCase() throws Exception {
        register("same@example.com", PASSWORD).andExpect(status().isCreated());

        register("SAME@Example.com", PASSWORD)
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.error").exists());
    }

    @Test
    void shortPasswordAndBadEmailReturn400() throws Exception {
        register("short@example.com", "too short")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.password").exists());

        register("not-an-email", PASSWORD)
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.email").exists());
    }

    // ---------- login ----------

    @Test
    void loginWorksAndIsCaseInsensitiveForTheEmail() throws Exception {
        register("login@example.com", PASSWORD).andExpect(status().isCreated());

        login("LOGIN@example.com", PASSWORD)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.token").exists());
    }

    @Test
    void wrongPasswordAndUnknownEmailBothReturn401WithTheSameMessage()
            throws Exception {

        register("known@example.com", PASSWORD).andExpect(status().isCreated());

        String wrongPassword = login("known@example.com", "wrong password!!")
                .andExpect(status().isUnauthorized())
                .andReturn().getResponse().getContentAsString();

        String unknownEmail = login("nobody@example.com", PASSWORD)
                .andExpect(status().isUnauthorized())
                .andReturn().getResponse().getContentAsString();

        assertEquals(wrongPassword, unknownEmail);
    }
}
