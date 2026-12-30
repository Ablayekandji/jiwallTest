package com.example.jiwalltest.identity;

import com.example.jiwalltest.bootstrap.DataSeeder;
import com.example.jiwalltest.identity.repositories.OrganizationRepository;
import com.example.jiwalltest.identity.repositories.UserProjectAssignmentRepository;
import com.example.jiwalltest.identity.repositories.UserRepository;
import com.example.jiwalltest.identity.security.RestAccessDeniedHandler;
import com.example.jiwalltest.project.repositories.LotRepository;
import com.example.jiwalltest.project.repositories.ProjectOrganizationRepository;
import com.example.jiwalltest.project.repositories.ProjectRepository;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class AuthenticationIntegrationTest {

    private static final String USER_PASSWORD = "UserTest123!";

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private RestAccessDeniedHandler restAccessDeniedHandler;

    @Autowired
    private DataSeeder dataSeeder;

    @Autowired
    private OrganizationRepository organizationRepository;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private UserProjectAssignmentRepository userProjectAssignmentRepository;

    @Autowired
    private ProjectRepository projectRepository;

    @Autowired
    private LotRepository lotRepository;

    @Autowired
    private ProjectOrganizationRepository projectOrganizationRepository;

    @Test
    void loginAvecIdentifiantsValidesRetourneUnJetonEtLUtilisateur() throws Exception {
        mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(loginBody("221770000001", USER_PASSWORD)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.accessToken").isNotEmpty())
                .andExpect(jsonPath("$.tokenType").value("Bearer"))
                .andExpect(jsonPath("$.expiresAt").exists())
                .andExpect(jsonPath("$.user.phone").value("221770000001"))
                .andExpect(jsonPath("$.user.fullName").value("Amadou"))
                .andExpect(jsonPath("$.user.role").value("INTERNAL_ENGINEER"))
                .andExpect(jsonPath("$.user.projectIds.length()").value(2));
    }

    @Test
    void loginAvecUnPrestataireExterneRetourneSonOrganisationEtSonProjet() throws Exception {
        mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(loginBody("221770000003", USER_PASSWORD)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.accessToken").isNotEmpty())
                .andExpect(jsonPath("$.user.phone").value("221770000003"))
                .andExpect(jsonPath("$.user.fullName").value("Moussa"))
                .andExpect(jsonPath("$.user.role").value("EXTERNAL_PROVIDER"))
                .andExpect(jsonPath("$.user.organizationId").isNumber())
                .andExpect(jsonPath("$.user.projectIds.length()").value(1));
    }

    @Test
    void loginAccepteUnTelephoneFormateAvecEspacesEtPlus() throws Exception {
        mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(loginBody("+221 77 000 00 01", USER_PASSWORD)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.accessToken").isNotEmpty())
                .andExpect(jsonPath("$.user.phone").value("221770000001"));
    }

    @Test
    void loginAccepteUnTelephoneLocalSansIndicatif() throws Exception {
        mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(loginBody("770000001", USER_PASSWORD)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.accessToken").isNotEmpty())
                .andExpect(jsonPath("$.user.phone").value("221770000001"));
    }

    @Test
    void loginAccepteUnTelephoneLocalAvecZeroInitial() throws Exception {
        mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(loginBody("0770000001", USER_PASSWORD)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.accessToken").isNotEmpty())
                .andExpect(jsonPath("$.user.phone").value("221770000001"));
    }

    @Test
    void loginAvecUnMauvaisMotDePasseRetourneUneErreurJson401() throws Exception {
        mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(loginBody("221770000001", "MauvaisMotDePasse!")))
                .andExpect(status().isUnauthorized())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.status").value(401))
                .andExpect(jsonPath("$.code").value("UNAUTHENTICATED"))
                .andExpect(jsonPath("$.message").value("Téléphone ou mot de passe incorrect."))
                .andExpect(jsonPath("$.path").value("/api/auth/login"));
    }

    @Test
    void loginAvecChampsManquantsRetourneUneErreurDeValidation() throws Exception {
        mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.code").value("VALIDATION_ERROR"))
                .andExpect(jsonPath("$.message").value("Les données fournies sont invalides."))
                .andExpect(jsonPath("$.fieldErrors.length()").value(2));
    }

    @Test
    void meSansJetonRetourneUneErreurJson401() throws Exception {
        mockMvc.perform(get("/api/auth/me"))
                .andExpect(status().isUnauthorized())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.status").value(401))
                .andExpect(jsonPath("$.code").value("UNAUTHENTICATED"))
                .andExpect(jsonPath("$.message").value("Authentification requise."))
                .andExpect(jsonPath("$.path").value("/api/auth/me"))
                .andExpect(jsonPath("$.fieldErrors").isArray());
    }

    @Test
    void meAvecUnJetonValideRetourneLUtilisateur() throws Exception {
        String token = loginAndExtractToken("221770000001", USER_PASSWORD);

        mockMvc.perform(get("/api/auth/me")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.phone").value("221770000001"))
                .andExpect(jsonPath("$.fullName").value("Amadou"))
                .andExpect(jsonPath("$.role").value("INTERNAL_ENGINEER"))
                .andExpect(jsonPath("$.projectIds.length()").value(2));
    }

    @Test
    void meAvecUnJetonInvalideRetourneUneErreurJson401() throws Exception {
        mockMvc.perform(get("/api/auth/me")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer jeton-invalide"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.status").value(401))
                .andExpect(jsonPath("$.code").value("UNAUTHENTICATED"))
                .andExpect(jsonPath("$.message").value("Jeton d'authentification invalide ou expiré."));
    }

    @Test
    void accessDeniedHandlerRetourneUneErreurJson403() throws Exception {
        MockHttpServletRequest request = new MockHttpServletRequest("GET", "/api/problems");
        MockHttpServletResponse response = new MockHttpServletResponse();

        restAccessDeniedHandler.handle(request, response, new AccessDeniedException("Accès refusé"));

        assertEquals(403, response.getStatus());
        assertTrue(response.getContentType().startsWith(MediaType.APPLICATION_JSON_VALUE));

        JsonNode body = objectMapper.readTree(response.getContentAsString());
        assertEquals(403, body.get("status").asInt());
        assertEquals("FORBIDDEN", body.get("code").asString());
        assertEquals("Accès refusé.", body.get("message").asString());
        assertEquals("/api/problems", body.get("path").asString());
    }

    @Test
    void seederEstIdempotent() {
        long organizations = organizationRepository.count();
        long users = userRepository.count();
        long assignments = userProjectAssignmentRepository.count();
        long projects = projectRepository.count();
        long lots = lotRepository.count();
        long projectOrganizations = projectOrganizationRepository.count();

        dataSeeder.run(null);

        assertEquals(organizations, organizationRepository.count());
        assertEquals(users, userRepository.count());
        assertEquals(assignments, userProjectAssignmentRepository.count());
        assertEquals(projects, projectRepository.count());
        assertEquals(lots, lotRepository.count());
        assertEquals(projectOrganizations, projectOrganizationRepository.count());
    }

    private String loginAndExtractToken(String phone, String password) throws Exception {
        MvcResult result = mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(loginBody(phone, password)))
                .andExpect(status().isOk())
                .andReturn();

        JsonNode body = objectMapper.readTree(result.getResponse().getContentAsString());
        return body.get("accessToken").asString();
    }

    private String loginBody(String phone, String password) throws Exception {
        return objectMapper.writeValueAsString(Map.of(
                "phone", phone,
                "password", password
        ));
    }
}
