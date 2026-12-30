package com.example.jiwalltest.observation;

import com.example.jiwalltest.identity.repositories.UserRepository;
import com.example.jiwalltest.observation.repositories.ObservationRepository;
import com.example.jiwalltest.observation.repositories.ProposalRepository;
import com.example.jiwalltest.problem.entities.Problem;
import com.example.jiwalltest.problem.entities.ProblemEventType;
import com.example.jiwalltest.problem.entities.ProblemStatus;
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
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class ObservationAuthorizationIntegrationTest {

    private static final String USER_PASSWORD = "UserTest123!";
    private static final String PHONE_AMADOU = "221770000001";
    private static final String PHONE_FATOU = "221770000002";
    private static final String PHONE_MOUSSA = "221770000003";
    private static final String PHONE_IBRAHIMA = "221770000004";

    private static final Instant MONDAY = Instant.parse("2026-12-21T09:00:00Z");
    private static final Instant WEDNESDAY = Instant.parse("2026-12-23T09:00:00Z");
    private static final Instant THURSDAY = Instant.parse("2026-12-24T09:00:00Z");
    private static final Instant FRIDAY = Instant.parse("2026-12-25T09:00:00Z");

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

    @Autowired
    private UserRepository userRepository;

    @BeforeEach
    void cleanProblemData() {
        deleteProblemData();
    }

    @AfterEach
    void cleanProblemDataAfterTest() {
        deleteProblemData();
    }

    private void deleteProblemData() {
        jdbcTemplate.update("delete from problem_concerned_organizations");
        jdbcTemplate.update("delete from problem_events");
        jdbcTemplate.update("delete from proposals");
        jdbcTemplate.update("delete from observations");
        jdbcTemplate.update("delete from problems");
    }

    @Test
    void unPrestataireNePeutPasSoumettreUneObservationSurUnProjetNonAutorise() throws Exception {
        String ibrahimaToken = login(PHONE_IBRAHIMA);
        String moussaToken = login(PHONE_MOUSSA);
        String fatouToken = login(PHONE_FATOU);

        JsonNode errorFromIbrahima = postObservationExpecting(
                ibrahimaToken,
                "Infiltration dans la salle de bain de l'A302.",
                MONDAY,
                403
        );
        assertEquals("FORBIDDEN", errorFromIbrahima.get("code").asString());
        assertEquals("Accès refusé.", errorFromIbrahima.get("message").asString());

        JsonNode errorFromMoussa = postObservationExpecting(
                moussaToken,
                "Fuite sur l'évacuation au B202.",
                MONDAY,
                403
        );
        assertEquals("FORBIDDEN", errorFromMoussa.get("code").asString());

        JsonNode errorFromFatou = postObservationExpecting(
                fatouToken,
                "Fuite sur l'évacuation au B202.",
                MONDAY,
                403
        );
        assertEquals("FORBIDDEN", errorFromFatou.get("code").asString());

        assertEquals(0, observationRepository.count());
        assertEquals(0, proposalRepository.count());
        assertEquals(0, problemRepository.count());
        assertEquals(0, problemEventRepository.count());
    }

    @Test
    void uneResolutionDeclareeParUnExterneNeCloturePasLeProbleme() throws Exception {
        String amadouToken = login(PHONE_AMADOU);
        String moussaToken = login(PHONE_MOUSSA);
        String fatouToken = login(PHONE_FATOU);

        JsonNode obs1 = postObservationExpecting(
                amadouToken,
                "Infiltration dans la salle de bain de l'A302. Il faut que le plombier passe avant vendredi.",
                MONDAY,
                201
        );
        long problemId = obs1.get("problemId").asLong();

        postObservationExpecting(
                moussaToken,
                "Joint refait dans la salle de bain de l'A302. Intervention terminée.",
                WEDNESDAY,
                201
        );
        assertEquals(
                ProblemStatus.INTERVENTION_DECLARED,
                problemRepository.findById(problemId).orElseThrow().getStatus()
        );

        // Même si l'IA propose RESOLUTION_CONFIRMATION, un externe ne peut pas clôturer.
        postObservationExpecting(
                moussaToken,
                "L'infiltration de la salle de bain de l'A302 est résolue.",
                THURSDAY,
                201
        );
        Problem afterExternalResolution = problemRepository.findById(problemId).orElseThrow();
        assertEquals(ProblemStatus.INTERVENTION_DECLARED, afterExternalResolution.getStatus());
        assertNull(afterExternalResolution.getResolvedAt());
        assertNull(afterExternalResolution.getResolvedById());
        assertEquals(
                ProblemEventType.INTERVENTION_DECLARED,
                problemEventRepository.findByProblemIdOrderByIdAsc(problemId).getLast().getEventType()
        );

        // Seul un ingénieur interne affecté au projet peut confirmer la résolution.
        postObservationExpecting(
                fatouToken,
                "L'infiltration de la salle de bain de l'A302 est résolue.",
                FRIDAY,
                201
        );
        Problem afterInternalResolution = problemRepository.findById(problemId).orElseThrow();
        assertEquals(ProblemStatus.RESOLVED, afterInternalResolution.getStatus());
        assertNotNull(afterInternalResolution.getResolvedAt());
        assertEquals(
                userRepository.findByPhone(PHONE_FATOU).orElseThrow().getId(),
                afterInternalResolution.getResolvedById()
        );
        assertEquals(
                ProblemEventType.RESOLUTION_CONFIRMED,
                problemEventRepository.findByProblemIdOrderByIdAsc(problemId).getLast().getEventType()
        );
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

    private JsonNode postObservationExpecting(
            String token,
            String text,
            Instant observedAt,
            int expectedStatus
    ) throws Exception {
        String body = objectMapper.writeValueAsString(Map.of(
                "text", text,
                "observedAt", observedAt.toString()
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
