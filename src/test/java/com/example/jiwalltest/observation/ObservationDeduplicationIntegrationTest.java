package com.example.jiwalltest.observation;

import com.example.jiwalltest.observation.repositories.ObservationRepository;
import com.example.jiwalltest.observation.repositories.ProposalRepository;
import com.example.jiwalltest.problem.repositories.ProblemEventRepository;
import com.example.jiwalltest.problem.repositories.ProblemRepository;
import java.time.Instant;
import java.util.Map;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class ObservationDeduplicationIntegrationTest {

    private static final String USER_PASSWORD = "UserTest123!";
    private static final String PHONE_AMADOU = "221770000001";
    private static final String PHONE_FATOU = "221770000002";
    private static final String INFILTRATION_TEXT =
            "Infiltration dans la salle de bain de l'A302. Il faut que le plombier passe avant vendredi.";

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Autowired
    private ObservationRepository observationRepository;

    @Autowired
    private ProposalRepository proposalRepository;

    @Autowired
    private ProblemRepository problemRepository;

    @Autowired
    private ProblemEventRepository problemEventRepository;

    private String amadouToken;
    private String fatouToken;

    @BeforeEach
    void setUp() throws Exception {
        cleanProblemData();
        amadouToken = login(PHONE_AMADOU);
        fatouToken = login(PHONE_FATOU);
    }

    @AfterEach
    void tearDown() {
        cleanProblemData();
    }

    private void cleanProblemData() {
        jdbcTemplate.update("delete from problem_concerned_organizations");
        jdbcTemplate.update("delete from problem_events");
        jdbcTemplate.update("delete from proposals");
        jdbcTemplate.update("delete from observations");
        jdbcTemplate.update("delete from problems");
    }

    @Test
    void memeAuteurMemeJourMemeTexteEstIgnoreQuelQueSoitLInstant() throws Exception {
        JsonNode first = postObservation(amadouToken, INFILTRATION_TEXT, "2026-12-21T10:05:00Z", 201);
        long firstId = first.get("id").asLong();

        long observations = observationRepository.count();
        long proposals = proposalRepository.count();
        long problems = problemRepository.count();
        long events = problemEventRepository.count();

        JsonNode duplicate = postObservation(amadouToken, INFILTRATION_TEXT, "2026-12-21T15:05:00Z", 200);

        assertEquals(firstId, duplicate.get("id").asLong());
        assertEquals(first.get("problemId").asLong(), duplicate.get("problemId").asLong());
        assertEquals("ATTACHED", duplicate.get("status").asString());
        assertEquals(observations, observationRepository.count());
        assertEquals(proposals, proposalRepository.count());
        assertEquals(problems, problemRepository.count());
        assertEquals(events, problemEventRepository.count());
    }

    @Test
    void uneRelanceLeLendemainEstConserveeCommeNouvelleObservation() throws Exception {
        JsonNode first = postObservation(amadouToken, INFILTRATION_TEXT, "2026-12-21T10:05:00Z", 201);
        JsonNode nextDay = postObservation(amadouToken, INFILTRATION_TEXT, "2026-12-22T10:05:00Z", 201);

        assertNotEquals(first.get("id").asLong(), nextDay.get("id").asLong());
        assertEquals(first.get("problemId").asLong(), nextDay.get("problemId").asLong());
        assertEquals(2, observationRepository.count());
        assertEquals(1, problemRepository.count());
    }

    @Test
    void leMemeJourMemeTexteParUnAutreAuteurEstConserve() throws Exception {
        JsonNode amadouObservation = postObservation(amadouToken, INFILTRATION_TEXT, "2026-12-21T10:05:00Z", 201);
        JsonNode fatouObservation = postObservation(fatouToken, INFILTRATION_TEXT, "2026-12-21T10:06:00Z", 201);

        assertNotEquals(amadouObservation.get("id").asLong(), fatouObservation.get("id").asLong());
        assertEquals(amadouObservation.get("problemId").asLong(), fatouObservation.get("problemId").asLong());
        assertEquals(2, observationRepository.count());
    }

    private String login(String phone) throws Exception {
        String body = objectMapper.writeValueAsString(Map.of(
                "phone", phone,
                "password", USER_PASSWORD
        ));
        MvcResult result = mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isOk())
                .andReturn();
        return objectMapper.readTree(result.getResponse().getContentAsString())
                .get("accessToken")
                .asString();
    }

    private JsonNode postObservation(
            String token,
            String text,
            String observedAt,
            int expectedStatus
    ) throws Exception {
        String body = objectMapper.writeValueAsString(Map.of(
                "text", text,
                "observedAt", Instant.parse(observedAt).toString()
        ));
        MvcResult result = mockMvc.perform(post("/api/observations")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().is(expectedStatus))
                .andReturn();
        return objectMapper.readTree(result.getResponse().getContentAsString());
    }
}
