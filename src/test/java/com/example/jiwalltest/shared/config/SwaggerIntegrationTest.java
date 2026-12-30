package com.example.jiwalltest.shared.config;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class SwaggerIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Test
    void apiDocsEstAccessibleSansJetonEtDeclareLesEndpointsEtLaSecuriteJwt() throws Exception {
        MvcResult result = mockMvc.perform(get("/v3/api-docs"))
                .andExpect(status().isOk())
                .andReturn();

        JsonNode spec = objectMapper.readTree(result.getResponse().getContentAsString());
        assertEquals("API Jiwall - Suivi des observations", spec.get("info").get("title").asString());

        JsonNode securityScheme = spec.get("components").get("securitySchemes").get("bearerAuth");
        assertNotNull(securityScheme);
        assertEquals("http", securityScheme.get("type").asString());
        assertEquals("bearer", securityScheme.get("scheme").asString());
        assertEquals("JWT", securityScheme.get("bearerFormat").asString());

        JsonNode paths = spec.get("paths");
        assertNotNull(paths.get("/api/auth/login"));
        assertNotNull(paths.get("/api/auth/me"));
        assertNotNull(paths.get("/api/observations"));
        assertNotNull(paths.get("/api/problems"));
        assertNotNull(paths.get("/api/problems/{id}"));
        JsonNode organizationsPath = paths.get("/api/problems/{id}/organizations/{organizationId}");
        assertNotNull(organizationsPath);
        assertNotNull(organizationsPath.get("post"));
        assertNotNull(organizationsPath.get("delete"));

        JsonNode loginOperation = paths.get("/api/auth/login").get("post");
        JsonNode loginSecurity = loginOperation.get("security");
        assertTrue(loginSecurity == null || loginSecurity.isNull());

        JsonNode meOperation = paths.get("/api/auth/me").get("get");
        assertNotNull(meOperation.get("security").get(0).get("bearerAuth"));

        JsonNode problemsOperation = paths.get("/api/problems").get("get");
        assertNotNull(problemsOperation.get("security").get(0).get("bearerAuth"));
    }

    @Test
    void swaggerUiEstAccessibleSansJeton() throws Exception {
        mockMvc.perform(get("/swagger-ui/index.html"))
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith(MediaType.TEXT_HTML));
    }

    @Test
    void lesEndpointsMetierRestentProtegesSansJeton() throws Exception {
        mockMvc.perform(get("/api/problems"))
                .andExpect(status().isUnauthorized());
    }
}
