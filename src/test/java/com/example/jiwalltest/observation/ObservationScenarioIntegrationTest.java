package com.example.jiwalltest.observation;

import com.example.jiwalltest.identity.entities.Organization;
import com.example.jiwalltest.identity.repositories.OrganizationRepository;
import com.example.jiwalltest.observation.repositories.ObservationRepository;
import com.example.jiwalltest.observation.repositories.ProposalRepository;
import com.example.jiwalltest.problem.entities.Problem;
import com.example.jiwalltest.problem.entities.ProblemEvent;
import com.example.jiwalltest.problem.entities.ProblemEventType;
import com.example.jiwalltest.problem.entities.ProblemNature;
import com.example.jiwalltest.problem.entities.ProblemStatus;
import com.example.jiwalltest.problem.repositories.ProblemEventRepository;
import com.example.jiwalltest.problem.repositories.ProblemRepository;
import com.example.jiwalltest.project.entities.Lot;
import com.example.jiwalltest.project.entities.Project;
import com.example.jiwalltest.project.repositories.LotRepository;
import com.example.jiwalltest.project.repositories.ProjectRepository;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.transaction.annotation.Transactional;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
class ObservationScenarioIntegrationTest {

    private static final String USER_PASSWORD = "UserTest123!";
    private static final String PHONE_AMADOU = "221770000001";
    private static final String PHONE_FATOU = "221770000002";
    private static final String PHONE_MOUSSA = "221770000003";
    private static final String PHONE_IBRAHIMA = "221770000004";

    private static final String OBSERVATION_1 =
            "Infiltration dans la salle de bain de l'A302. Il faut que le plombier passe avant vendredi.";
    private static final String OBSERVATION_2 =
            "L'infiltration de la salle de bain de l'A302 n'est toujours pas réglée.";
    private static final String OBSERVATION_3 =
            "Joint refait dans la salle de bain de l'A302. Intervention terminée.";
    private static final String OBSERVATION_4 =
            "Je suis repassée à l'A302, l'infiltration est toujours là.";
    private static final String OBSERVATION_5 =
            "Encore une infiltration dans une salle de bain sur Aloe.";
    private static final String OBSERVATION_6 =
            "Fuite sur l'évacuation au B202.";

    private static final Instant MONDAY = Instant.parse("2026-12-21T09:00:00Z");
    private static final Instant TUESDAY = Instant.parse("2026-12-22T09:00:00Z");
    private static final Instant WEDNESDAY = Instant.parse("2026-12-23T09:00:00Z");
    private static final Instant THURSDAY_FATOU = Instant.parse("2026-12-24T09:00:00Z");
    private static final Instant THURSDAY_AMADOU = Instant.parse("2026-12-24T11:00:00Z");
    private static final Instant FRIDAY = Instant.parse("2026-12-25T09:00:00Z");

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private ProblemRepository problemRepository;

    @Autowired
    private ProblemEventRepository problemEventRepository;

    @Autowired
    private ObservationRepository observationRepository;

    @Autowired
    private ProposalRepository proposalRepository;

    @Autowired
    private OrganizationRepository organizationRepository;

    @Autowired
    private ProjectRepository projectRepository;

    @Autowired
    private LotRepository lotRepository;

    @Test
    void scenarioCompletDesSixObservations() throws Exception {
        long moussaOrganizationId = organizationId("Plomberie Moussa");
        long ibrahimaOrganizationId = organizationId("Plomberie Ibrahima");
        long aloeProjectId = projectId("ALOE");
        long baobabProjectId = projectId("BAOBAB");
        long lotA302Id = lotId("A302");
        long lotB202Id = lotId("B202");

        String amadouToken = login(PHONE_AMADOU);
        String fatouToken = login(PHONE_FATOU);
        String moussaToken = login(PHONE_MOUSSA);
        String ibrahimaToken = login(PHONE_IBRAHIMA);

        // Observation 1 : création du problème A302 et ajout automatique de l'organisation plomberie.
        JsonNode obs1 = postObservation(amadouToken, OBSERVATION_1, MONDAY);
        assertEquals("ATTACHED", obs1.get("status").asString());
        assertEquals(OBSERVATION_1, obs1.get("rawText").asString());
        assertEquals("simulated", obs1.get("proposal").get("provider").asString());
        assertEquals("A302", obs1.get("proposal").get("lotCode").asString());
        assertEquals("salle de bain", obs1.get("proposal").get("room").asString());
        assertEquals("INFILTRATION", obs1.get("proposal").get("problemNature").asString());
        assertTrue(obs1.get("proposal").get("projectCode").isNull());
        assertTrue(obs1.get("clarificationQuestion").isNull());

        long problemA302 = obs1.get("problemId").asLong();
        Problem problem1 = problemRepository.findById(problemA302).orElseThrow();
        assertEquals(ProblemStatus.OPEN, problem1.getStatus());
        assertEquals(aloeProjectId, problem1.getProjectId());
        assertEquals(lotA302Id, problem1.getLotId());
        assertEquals(ProblemNature.INFILTRATION, problem1.getProblemNature());
        assertTrue(problem1.getConcernedOrganizationIds().contains(moussaOrganizationId));
        assertNull(problem1.getResolvedAt());
        assertNull(problem1.getResolvedById());

        List<ProblemEvent> events1 = problemEventRepository.findByProblemIdOrderByIdAsc(problemA302);
        assertEquals(2, events1.size());
        assertEquals(ProblemEventType.PROBLEM_CREATED, events1.get(0).getEventType());
        assertEquals(ProblemEventType.ORGANIZATION_ADDED, events1.get(1).getEventType());
        assertNull(events1.get(1).getActorId());

        // Observation 2 : rattachement au même problème, toujours ouvert.
        JsonNode obs2 = postObservation(fatouToken, OBSERVATION_2, TUESDAY);
        assertEquals("ATTACHED", obs2.get("status").asString());
        assertEquals(problemA302, obs2.get("problemId").asLong());
        assertEquals(ProblemStatus.OPEN, problemRepository.findById(problemA302).orElseThrow().getStatus());

        List<ProblemEvent> events2 = problemEventRepository.findByProblemIdOrderByIdAsc(problemA302);
        assertEquals(3, events2.size());
        assertEquals(ProblemEventType.OBSERVATION_ATTACHED, events2.getLast().getEventType());

        // Observation 3 : intervention déclarée par un externe, le problème n'est pas résolu.
        JsonNode obs3 = postObservation(moussaToken, OBSERVATION_3, WEDNESDAY);
        assertEquals("ATTACHED", obs3.get("status").asString());
        assertEquals(problemA302, obs3.get("problemId").asLong());
        Problem after3 = problemRepository.findById(problemA302).orElseThrow();
        assertEquals(ProblemStatus.INTERVENTION_DECLARED, after3.getStatus());
        assertNull(after3.getResolvedAt());
        assertNull(after3.getResolvedById());

        List<ProblemEvent> events3 = problemEventRepository.findByProblemIdOrderByIdAsc(problemA302);
        assertEquals(4, events3.size());
        assertEquals(ProblemEventType.INTERVENTION_DECLARED, events3.getLast().getEventType());

        // Observation 4 : l'ingénieure interne constate que l'infiltration persiste, retour à OPEN.
        JsonNode obs4 = postObservation(fatouToken, OBSERVATION_4, THURSDAY_FATOU);
        assertEquals("ATTACHED", obs4.get("status").asString());
        assertEquals(problemA302, obs4.get("problemId").asLong());
        Problem after4 = problemRepository.findById(problemA302).orElseThrow();
        assertEquals(ProblemStatus.OPEN, after4.getStatus());

        List<ProblemEvent> events4 = problemEventRepository.findByProblemIdOrderByIdAsc(problemA302);
        assertEquals(5, events4.size());
        assertEquals(ProblemEventType.RESOLUTION_DISPUTED, events4.getLast().getEventType());
        long problemA302EventCount = events4.size();

        // Observation 5 : aucun lot inventé, nouveau problème à préciser et lien possible non confirmé.
        JsonNode obs5 = postObservation(amadouToken, OBSERVATION_5, THURSDAY_AMADOU);
        assertEquals("NEEDS_CLARIFICATION", obs5.get("status").asString());
        long clarificationProblemId = obs5.get("problemId").asLong();
        assertNotEquals(problemA302, clarificationProblemId);
        assertEquals(problemA302, obs5.get("possiblyRelatedProblemId").asLong());
        assertFalse(obs5.get("clarificationQuestion").isNull());
        assertTrue(obs5.get("proposal").get("lotCode").isNull());
        assertEquals("ALOE", obs5.get("proposal").get("projectCode").asString());
        assertEquals("salle de bain", obs5.get("proposal").get("room").asString());
        assertEquals("INFILTRATION", obs5.get("proposal").get("problemNature").asString());

        Problem clarificationProblem = problemRepository.findById(clarificationProblemId).orElseThrow();
        assertEquals(ProblemStatus.NEEDS_CLARIFICATION, clarificationProblem.getStatus());
        assertEquals(aloeProjectId, clarificationProblem.getProjectId());
        assertNull(clarificationProblem.getLotId());
        assertEquals(ProblemNature.INFILTRATION, clarificationProblem.getProblemNature());
        assertTrue(clarificationProblem.getConcernedOrganizationIds().isEmpty());
        assertEquals(
                problemA302EventCount,
                problemEventRepository.findByProblemIdOrderByIdAsc(problemA302).size()
        );

        List<ProblemEvent> clarificationEvents =
                problemEventRepository.findByProblemIdOrderByIdAsc(clarificationProblemId);
        assertEquals(2, clarificationEvents.size());
        assertEquals(ProblemEventType.PROBLEM_CREATED, clarificationEvents.get(0).getEventType());
        assertEquals(ProblemEventType.CLARIFICATION_REQUESTED, clarificationEvents.get(1).getEventType());

        // Observation 6 : nouveau problème distinct sur Baobab / B202.
        JsonNode obs6 = postObservation(ibrahimaToken, OBSERVATION_6, FRIDAY);
        assertEquals("ATTACHED", obs6.get("status").asString());
        long problemB202 = obs6.get("problemId").asLong();
        assertNotEquals(problemA302, problemB202);
        assertNotEquals(clarificationProblemId, problemB202);
        assertEquals("B202", obs6.get("proposal").get("lotCode").asString());
        assertEquals("LEAK", obs6.get("proposal").get("problemNature").asString());
        assertTrue(obs6.get("proposal").get("projectCode").isNull());
        assertTrue(obs6.get("proposal").get("room").isNull());

        Problem problem6 = problemRepository.findById(problemB202).orElseThrow();
        assertEquals(ProblemStatus.OPEN, problem6.getStatus());
        assertEquals(baobabProjectId, problem6.getProjectId());
        assertEquals(lotB202Id, problem6.getLotId());
        assertEquals(ProblemNature.LEAK, problem6.getProblemNature());
        assertTrue(problem6.getConcernedOrganizationIds().contains(ibrahimaOrganizationId));
        assertFalse(problem6.getConcernedOrganizationIds().contains(moussaOrganizationId));

        assertEquals(3, problemRepository.count());
        assertEquals(6, observationRepository.count());
        assertEquals(6, proposalRepository.count());
        assertEquals(
                9,
                problemEventRepository.findByProblemIdOrderByIdAsc(problemA302).size()
                        + problemEventRepository.findByProblemIdOrderByIdAsc(clarificationProblemId).size()
                        + problemEventRepository.findByProblemIdOrderByIdAsc(problemB202).size()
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

    private JsonNode postObservation(String token, String text, Instant observedAt) throws Exception {
        String body = objectMapper.writeValueAsString(Map.of(
                "text", text,
                "observedAt", observedAt.toString()
        ));
        MvcResult result = mockMvc.perform(post("/api/observations")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isCreated())
                .andReturn();
        return objectMapper.readTree(result.getResponse().getContentAsString());
    }

    private long organizationId(String name) {
        return organizationRepository.findAll().stream()
                .filter(organization -> organization.getName().equals(name))
                .map(Organization::getId)
                .findFirst()
                .orElseThrow();
    }

    private long projectId(String code) {
        return projectRepository.findAll().stream()
                .filter(project -> project.getCode().equals(code))
                .map(Project::getId)
                .findFirst()
                .orElseThrow();
    }

    private long lotId(String code) {
        return lotRepository.findAll().stream()
                .filter(lot -> lot.getCode().equals(code))
                .map(Lot::getId)
                .findFirst()
                .orElseThrow();
    }
}
