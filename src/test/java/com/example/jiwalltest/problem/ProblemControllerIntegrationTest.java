package com.example.jiwalltest.problem;

import com.example.jiwalltest.identity.entities.Organization;
import com.example.jiwalltest.identity.repositories.OrganizationRepository;
import java.time.Instant;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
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
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class ProblemControllerIntegrationTest {

    private static final String USER_PASSWORD = "UserTest123!";
    private static final String ADMIN_PASSWORD = "AdminTest123!";
    private static final String PHONE_ADMIN = "221770000000";
    private static final String PHONE_AMADOU = "221770000001";
    private static final String PHONE_FATOU = "221770000002";
    private static final String PHONE_MOUSSA = "221770000003";
    private static final String PHONE_IBRAHIMA = "221770000004";

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Autowired
    private OrganizationRepository organizationRepository;

    private String adminToken;
    private String amadouToken;
    private String fatouToken;
    private String moussaToken;
    private String ibrahimaToken;
    private long problemA302;
    private long problemClarification;
    private long problemB202;

    @BeforeEach
    void setUp() throws Exception {
        cleanProblemData();
        adminToken = login(PHONE_ADMIN, ADMIN_PASSWORD);
        amadouToken = login(PHONE_AMADOU, USER_PASSWORD);
        fatouToken = login(PHONE_FATOU, USER_PASSWORD);
        moussaToken = login(PHONE_MOUSSA, USER_PASSWORD);
        ibrahimaToken = login(PHONE_IBRAHIMA, USER_PASSWORD);

        problemA302 = postObservation(
                amadouToken,
                "Infiltration dans la salle de bain de l'A302. Il faut que le plombier passe avant vendredi.",
                "2026-12-21T09:00:00Z"
        ).get("problemId").asLong();
        postObservation(
                fatouToken,
                "L'infiltration de la salle de bain de l'A302 n'est toujours pas réglée.",
                "2026-12-22T09:00:00Z"
        );
        postObservation(
                moussaToken,
                "Joint refait dans la salle de bain de l'A302. Intervention terminée.",
                "2026-12-23T09:00:00Z"
        );
        postObservation(
                fatouToken,
                "Je suis repassée à l'A302, l'infiltration est toujours là.",
                "2026-12-24T09:00:00Z"
        );
        problemClarification = postObservation(
                amadouToken,
                "Encore une infiltration dans une salle de bain sur Aloe.",
                "2026-12-24T11:00:00Z"
        ).get("problemId").asLong();
        problemB202 = postObservation(
                ibrahimaToken,
                "Fuite sur l'évacuation au B202.",
                "2026-12-25T09:00:00Z"
        ).get("problemId").asLong();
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
    void adminEtAmadouVoientLesTroisProblemes() throws Exception {
        assertEquals(Set.of(problemA302, problemClarification, problemB202), listProblemIds(adminToken));
        assertEquals(Set.of(problemA302, problemClarification, problemB202), listProblemIds(amadouToken));
    }

    @Test
    void fatouVoitUniquementLesProblemesAloe() throws Exception {
        assertEquals(Set.of(problemA302, problemClarification), listProblemIds(fatouToken));
    }

    @Test
    void moussaNeVoitQueLeProblemeQuiConcerneSonOrganisation() throws Exception {
        JsonNode problems = listProblems(moussaToken);
        assertEquals(1, problems.size());
        JsonNode problem = problems.get(0);
        assertEquals(problemA302, problem.get("id").asLong());
        assertEquals("ALOE", problem.get("project").get("code").asString());
        assertEquals("A302", problem.get("lot").get("code").asString());
        assertEquals("OPEN", problem.get("status").asString());
        assertEquals(1, problem.get("concernedOrganizations").size());
        assertEquals(
                "Plomberie Moussa",
                problem.get("concernedOrganizations").get(0).get("name").asString()
        );
    }

    @Test
    void ibrahimaNeVoitQueLeProblemeBaobab() throws Exception {
        assertEquals(Set.of(problemB202), listProblemIds(ibrahimaToken));
    }

    @Test
    void detailDuProblemeA302ContientLHistoriqueComplet() throws Exception {
        MvcResult result = mockMvc.perform(get("/api/problems/{id}", problemA302)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + moussaToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.project.code").value("ALOE"))
                .andExpect(jsonPath("$.lot.code").value("A302"))
                .andExpect(jsonPath("$.room").value("salle de bain"))
                .andExpect(jsonPath("$.problemNature").value("INFILTRATION"))
                .andExpect(jsonPath("$.status").value("OPEN"))
                .andReturn();

        JsonNode detail = objectMapper.readTree(result.getResponse().getContentAsString());
        assertEquals(
                "Plomberie Moussa",
                detail.get("concernedOrganizations").get(0).get("name").asString()
        );

        JsonNode events = detail.get("events");
        assertEquals(5, events.size());

        assertEquals("PROBLEM_CREATED", events.get(0).get("eventType").asString());
        assertEquals("Amadou", events.get(0).get("actorName").asString());

        assertEquals("ORGANIZATION_ADDED", events.get(1).get("eventType").asString());
        assertTrue(events.get(1).get("actorId").isNull());
        assertTrue(events.get(1).get("relatedOrganizationId").isNumber());

        assertEquals("OBSERVATION_ATTACHED", events.get(2).get("eventType").asString());
        assertEquals("Fatou", events.get(2).get("actorName").asString());
        assertEquals("OPEN", events.get(2).get("previousStatus").asString());
        assertEquals("OPEN", events.get(2).get("newStatus").asString());

        assertEquals("INTERVENTION_DECLARED", events.get(3).get("eventType").asString());
        assertEquals("Moussa", events.get(3).get("actorName").asString());
        assertEquals("OPEN", events.get(3).get("previousStatus").asString());
        assertEquals("INTERVENTION_DECLARED", events.get(3).get("newStatus").asString());

        assertEquals("RESOLUTION_DISPUTED", events.get(4).get("eventType").asString());
        assertEquals("Fatou", events.get(4).get("actorName").asString());
        assertEquals("INTERVENTION_DECLARED", events.get(4).get("previousStatus").asString());
        assertEquals("OPEN", events.get(4).get("newStatus").asString());
    }

    @Test
    void detailDuProblemeAvecClarificationRetourneSesEvenements() throws Exception {
        MvcResult result = mockMvc.perform(get("/api/problems/{id}", problemClarification)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + amadouToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.project.code").value("ALOE"))
                .andExpect(jsonPath("$.lot").doesNotExist())
                .andExpect(jsonPath("$.status").value("NEEDS_CLARIFICATION"))
                .andReturn();

        JsonNode detail = objectMapper.readTree(result.getResponse().getContentAsString());
        assertEquals(0, detail.get("concernedOrganizations").size());
        JsonNode events = detail.get("events");
        assertEquals(2, events.size());
        assertEquals("PROBLEM_CREATED", events.get(0).get("eventType").asString());
        assertEquals("CLARIFICATION_REQUESTED", events.get(1).get("eventType").asString());
        assertTrue(events.get(1).get("description").asString().contains("Dans quel lot"));
    }

    @Test
    void detailProblemeNonAutoriseRetourne403() throws Exception {
        mockMvc.perform(get("/api/problems/{id}", problemA302)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + ibrahimaToken))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value("FORBIDDEN"));

        mockMvc.perform(get("/api/problems/{id}", problemB202)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + moussaToken))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value("FORBIDDEN"));

        mockMvc.perform(get("/api/problems/{id}", problemClarification)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + moussaToken))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value("FORBIDDEN"));
    }

    @Test
    void detailProblemeInexistantRetourne404() throws Exception {
        mockMvc.perform(get("/api/problems/{id}", 999_999L)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + amadouToken))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("NOT_FOUND"))
                .andExpect(jsonPath("$.message").value("Problème introuvable."));
    }

    @Test
    void ajoutEtRetraitManuelDOrganisationMettentAJourHistoriqueEtAcces() throws Exception {
        long moussaOrganizationId = organizationId("Plomberie Moussa");

        JsonNode initialDetail = detail(amadouToken, problemA302);
        assertEquals(1, initialDetail.get("concernedOrganizations").size());
        assertEquals(
                "EXTERNAL",
                initialDetail.get("concernedOrganizations").get(0).get("type").asString()
        );

        MvcResult removeResult = mockMvc.perform(delete(
                                "/api/problems/{id}/organizations/{organizationId}",
                                problemA302,
                                moussaOrganizationId
                        )
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + amadouToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.concernedOrganizations.length()").value(0))
                .andExpect(jsonPath("$.events.length()").value(6))
                .andExpect(jsonPath("$.events[5].eventType").value("ORGANIZATION_REMOVED"))
                .andExpect(jsonPath("$.events[5].actorName").value("Amadou"))
                .andReturn();
        JsonNode removedDetail = objectMapper.readTree(removeResult.getResponse().getContentAsString());
        assertEquals(
                moussaOrganizationId,
                removedDetail.get("events").get(5).get("relatedOrganizationId").asLong()
        );

        assertEquals(0, listProblems(moussaToken).size());
        mockMvc.perform(get("/api/problems/{id}", problemA302)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + moussaToken))
                .andExpect(status().isForbidden());

        // Retrait d'une organisation absente : no-op sans événement.
        mockMvc.perform(delete(
                                "/api/problems/{id}/organizations/{organizationId}",
                                problemA302,
                                moussaOrganizationId
                        )
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + amadouToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.events.length()").value(6));

        MvcResult addResult = mockMvc.perform(post(
                                "/api/problems/{id}/organizations/{organizationId}",
                                problemA302,
                                moussaOrganizationId
                        )
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + amadouToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.concernedOrganizations.length()").value(1))
                .andExpect(jsonPath("$.events.length()").value(7))
                .andExpect(jsonPath("$.events[6].eventType").value("ORGANIZATION_ADDED"))
                .andExpect(jsonPath("$.events[6].actorName").value("Amadou"))
                .andReturn();
        JsonNode addedDetail = objectMapper.readTree(addResult.getResponse().getContentAsString());
        assertEquals(
                moussaOrganizationId,
                addedDetail.get("events").get(6).get("relatedOrganizationId").asLong()
        );

        // Ajout d'une organisation déjà présente : no-op sans événement.
        mockMvc.perform(post(
                                "/api/problems/{id}/organizations/{organizationId}",
                                problemA302,
                                moussaOrganizationId
                        )
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + amadouToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.events.length()").value(7));

        assertEquals(Set.of(problemA302), listProblemIds(moussaToken));
    }

    @Test
    void prestatairesEtInterneNonAffecteNePeuventPasGererLesOrganisations() throws Exception {
        long moussaOrganizationId = organizationId("Plomberie Moussa");
        long ibrahimaOrganizationId = organizationId("Plomberie Ibrahima");

        mockMvc.perform(post(
                                "/api/problems/{id}/organizations/{organizationId}",
                                problemA302,
                                moussaOrganizationId
                        )
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + moussaToken))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value("FORBIDDEN"));

        mockMvc.perform(delete(
                                "/api/problems/{id}/organizations/{organizationId}",
                                problemA302,
                                moussaOrganizationId
                        )
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + moussaToken))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value("FORBIDDEN"));

        mockMvc.perform(post(
                                "/api/problems/{id}/organizations/{organizationId}",
                                problemA302,
                                moussaOrganizationId
                        )
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + ibrahimaToken))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value("FORBIDDEN"));

        // Fatou est ingénieure interne mais n'est pas affectée au projet Baobab.
        mockMvc.perform(delete(
                                "/api/problems/{id}/organizations/{organizationId}",
                                problemB202,
                                ibrahimaOrganizationId
                        )
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + fatouToken))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value("FORBIDDEN"));
    }

    @Test
    void organisationsInvalidesSontRefuseesAvecUnMessageClair() throws Exception {
        long jiwallOrganizationId = organizationId("Jiwall");
        long moussaOrganizationId = organizationId("Plomberie Moussa");
        long ibrahimaOrganizationId = organizationId("Plomberie Ibrahima");

        mockMvc.perform(post(
                                "/api/problems/{id}/organizations/{organizationId}",
                                problemA302,
                                jiwallOrganizationId
                        )
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + amadouToken))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("BUSINESS_RULE_VIOLATION"))
                .andExpect(jsonPath("$.message").value(
                        "Seule une organisation externe peut être ajoutée à un problème."
                ));

        mockMvc.perform(post(
                                "/api/problems/{id}/organizations/{organizationId}",
                                problemA302,
                                ibrahimaOrganizationId
                        )
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + amadouToken))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("BUSINESS_RULE_VIOLATION"))
                .andExpect(jsonPath("$.message").value(
                        "Cette organisation n'intervient pas sur le projet de ce problème."
                ));

        mockMvc.perform(post(
                                "/api/problems/{id}/organizations/{organizationId}",
                                problemA302,
                                999_999L
                        )
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + amadouToken))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("NOT_FOUND"))
                .andExpect(jsonPath("$.message").value("Organisation introuvable."));

        mockMvc.perform(post(
                                "/api/problems/{id}/organizations/{organizationId}",
                                999_999L,
                                moussaOrganizationId
                        )
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + amadouToken))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("NOT_FOUND"))
                .andExpect(jsonPath("$.message").value("Problème introuvable."));

        JsonNode detail = detail(amadouToken, problemA302);
        assertEquals(1, detail.get("concernedOrganizations").size());
        assertEquals(5, detail.get("events").size());
    }

    private JsonNode listProblems(String token) throws Exception {
        MvcResult result = mockMvc.perform(get("/api/problems")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token))
                .andExpect(status().isOk())
                .andReturn();
        return objectMapper.readTree(result.getResponse().getContentAsString());
    }

    private JsonNode detail(String token, long problemId) throws Exception {
        MvcResult result = mockMvc.perform(get("/api/problems/{id}", problemId)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token))
                .andExpect(status().isOk())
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

    private Set<Long> listProblemIds(String token) throws Exception {
        JsonNode problems = listProblems(token);
        Set<Long> ids = new HashSet<>();
        for (JsonNode problem : problems) {
            ids.add(problem.get("id").asLong());
        }
        return ids;
    }

    private String login(String phone, String password) throws Exception {
        String body = objectMapper.writeValueAsString(Map.of(
                "phone", phone,
                "password", password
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

    private JsonNode postObservation(String token, String text, String observedAt) throws Exception {
        String body = objectMapper.writeValueAsString(Map.of(
                "text", text,
                "observedAt", Instant.parse(observedAt).toString()
        ));
        MvcResult result = mockMvc.perform(post("/api/observations")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isCreated())
                .andReturn();
        return objectMapper.readTree(result.getResponse().getContentAsString());
    }
}
