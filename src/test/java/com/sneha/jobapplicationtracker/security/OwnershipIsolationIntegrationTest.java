package com.sneha.jobapplicationtracker.security;

import com.jayway.jsonpath.JsonPath;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.context.WebApplicationContext;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.UUID;

import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

// Two real users, real tokens, real HTTP calls: one user must never be able to
// see, change, delete or count another user's data.
@SpringBootTest
@Transactional
class OwnershipIsolationIntegrationTest {

    private static final String PASSWORD = "correct horse battery";

    @Autowired
    private WebApplicationContext context;

    private MockMvc mockMvc;
    private String alice;
    private String bob;

    @BeforeEach
    void setUp() throws Exception {
        mockMvc = MockMvcBuilders
                .webAppContextSetup(context)
                .apply(springSecurity())
                .build();

        alice = registerAndGetToken("alice");
        bob = registerAndGetToken("bob");
    }

    // ---------- applications ----------

    @Test
    void eachUserOnlySeesTheirOwnApplications() throws Exception {
        createApplication(alice, "Alice One");
        createApplication(alice, "Alice Two");
        createApplication(bob, "Bob One");

        as(alice, get("/api/applications"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(2));

        as(bob, get("/api/applications"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].companyName").value("Bob One"));
    }

    @Test
    void anotherUsersApplicationLooksLikeAMissingOne() throws Exception {
        long id = createApplication(alice, "Alice Only");

        as(bob, get("/api/applications/" + id))
                .andExpect(status().isNotFound());

        as(bob, put("/api/applications/" + id)
                .contentType(MediaType.APPLICATION_JSON)
                .content(applicationJson("Hijacked")))
                .andExpect(status().isNotFound());

        as(bob, delete("/api/applications/" + id))
                .andExpect(status().isNotFound());

        // Alice's application is untouched.
        as(alice, get("/api/applications/" + id))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.companyName").value("Alice Only"));
    }

    @Test
    void searchFilterPagingAndStatsAreScopedToTheUser() throws Exception {
        createApplication(alice, "Acme");

        as(bob, get("/api/applications/search").param("companyName", "Acme"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(0));

        as(bob, get("/api/applications/filter").param("status", "Applied"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(0));

        as(bob, get("/api/applications/page"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(0));

        as(bob, get("/api/applications/search/page").param("companyName", "Acme"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(0));

        as(bob, get("/api/applications/filter/page").param("status", "Applied"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(0));

        as(bob, get("/api/applications/dashboard/stats"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalApplications").value(0))
                .andExpect(jsonPath("$.applied").value(0));

        // Alice sees her own application through the same endpoints.
        as(alice, get("/api/applications/search").param("companyName", "Acme"))
                .andExpect(jsonPath("$.length()").value(1));

        as(alice, get("/api/applications/dashboard/stats"))
                .andExpect(jsonPath("$.totalApplications").value(1));
    }

    @Test
    void anotherUsersStatusHistoryIsNotReachable() throws Exception {
        long id = createApplication(alice, "Alice History");

        as(bob, get("/api/applications/" + id + "/history"))
                .andExpect(status().isNotFound());

        as(alice, get("/api/applications/" + id + "/history"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1));
    }

    @Test
    void theOwnerCannotBeChosenInTheRequest() throws Exception {
        // Extra fields that try to name an owner are ignored.
        String body = "{\"companyName\":\"Sneaky\",\"jobTitle\":\"Developer\","
                + "\"status\":\"Applied\",\"appliedDate\":\"" + LocalDate.now() + "\","
                + "\"userId\":1,\"user\":{\"id\":1}}";

        as(alice, post("/api/applications")
                .contentType(MediaType.APPLICATION_JSON)
                .content(body))
                .andExpect(status().is2xxSuccessful());

        as(alice, get("/api/applications"))
                .andExpect(jsonPath("$.length()").value(1));

        as(bob, get("/api/applications"))
                .andExpect(jsonPath("$.length()").value(0));
    }

    // ---------- interviews ----------

    @Test
    void cannotScheduleAnInterviewForAnotherUsersApplication() throws Exception {
        long aliceApplication = createApplication(alice, "Alice Company");

        as(bob, post("/api/interviews")
                .contentType(MediaType.APPLICATION_JSON)
                .content(interviewJson(aliceApplication)))
                .andExpect(status().isNotFound());

        // Alice's application was not moved to Interview by Bob's attempt.
        as(alice, get("/api/applications/" + aliceApplication))
                .andExpect(jsonPath("$.status").value("Applied"));

        as(alice, get("/api/interviews"))
                .andExpect(jsonPath("$.length()").value(0));
    }

    @Test
    void interviewsAreHiddenAndProtectedFromOtherUsers() throws Exception {
        long aliceApplication = createApplication(alice, "Alice Company");
        long bobApplication = createApplication(bob, "Bob Company");
        long interviewId = createInterview(alice, aliceApplication);

        as(bob, get("/api/interviews"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(0));

        // Bob cannot edit or delete it, even by pointing it at his own application.
        as(bob, put("/api/interviews/" + interviewId)
                .contentType(MediaType.APPLICATION_JSON)
                .content(interviewJson(bobApplication)))
                .andExpect(status().isNotFound());

        as(bob, delete("/api/interviews/" + interviewId))
                .andExpect(status().isNotFound());

        as(alice, get("/api/interviews"))
                .andExpect(jsonPath("$.length()").value(1));
    }

    @Test
    void cannotMoveAnInterviewToAnotherUsersApplication() throws Exception {
        long aliceApplication = createApplication(alice, "Alice Company");
        long bobApplication = createApplication(bob, "Bob Company");
        long interviewId = createInterview(alice, aliceApplication);

        as(alice, put("/api/interviews/" + interviewId)
                .contentType(MediaType.APPLICATION_JSON)
                .content(interviewJson(bobApplication)))
                .andExpect(status().isNotFound());

        // Bob's application was not touched.
        as(bob, get("/api/applications/" + bobApplication))
                .andExpect(jsonPath("$.status").value("Applied"));
    }

    // ---------- analytics ----------

    @Test
    void analyticsOnlyCountTheUsersOwnData() throws Exception {
        long first = createApplication(alice, "Alice One");
        createApplication(alice, "Alice Two");
        createInterview(alice, first);

        as(bob, get("/api/analytics"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.funnel.totalApplications").value(0))
                .andExpect(jsonPath("$.funnel.reachedInterviewStage").value(0))
                .andExpect(jsonPath("$.insights.totalInterviews").value(0));

        as(bob, get("/api/analytics/market"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalApplications").value(0));

        as(alice, get("/api/analytics"))
                .andExpect(jsonPath("$.funnel.totalApplications").value(2))
                .andExpect(jsonPath("$.funnel.reachedInterviewStage").value(1))
                .andExpect(jsonPath("$.insights.totalInterviews").value(1));

        as(alice, get("/api/analytics/market"))
                .andExpect(jsonPath("$.totalApplications").value(2));
    }

    // ---------- helpers ----------

    private String registerAndGetToken(String name) throws Exception {
        String email = name + "-" + UUID.randomUUID().toString().substring(0, 8)
                + "@example.com";

        MvcResult result = mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"" + email
                                + "\",\"password\":\"" + PASSWORD + "\"}"))
                .andExpect(status().isCreated())
                .andReturn();

        return JsonPath.read(result.getResponse().getContentAsString(), "$.token");
    }

    private ResultActions as(String token, MockHttpServletRequestBuilder request)
            throws Exception {
        return mockMvc.perform(request.header("Authorization", "Bearer " + token));
    }

    private long createApplication(String token, String company) throws Exception {
        MvcResult result = as(token, post("/api/applications")
                .contentType(MediaType.APPLICATION_JSON)
                .content(applicationJson(company)))
                .andExpect(status().is2xxSuccessful())
                .andReturn();

        return ((Number) JsonPath.read(
                result.getResponse().getContentAsString(), "$.id")).longValue();
    }

    private long createInterview(String token, long applicationId) throws Exception {
        MvcResult result = as(token, post("/api/interviews")
                .contentType(MediaType.APPLICATION_JSON)
                .content(interviewJson(applicationId)))
                .andExpect(status().isCreated())
                .andReturn();

        return ((Number) JsonPath.read(
                result.getResponse().getContentAsString(), "$.id")).longValue();
    }

    private static String applicationJson(String company) {
        return "{\"companyName\":\"" + company + "\",\"jobTitle\":\"Developer\","
                + "\"status\":\"Applied\",\"appliedDate\":\"" + LocalDate.now() + "\"}";
    }

    private static String interviewJson(long applicationId) {
        return "{\"applicationId\":" + applicationId
                + ",\"round\":\"TECHNICAL\",\"mode\":\"ONLINE\","
                + "\"scheduledAt\":\"" + LocalDateTime.now().plusDays(7).withNano(0) + "\"}";
    }
}
