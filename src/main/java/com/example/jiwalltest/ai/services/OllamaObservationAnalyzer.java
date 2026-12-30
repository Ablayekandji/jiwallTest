package com.example.jiwalltest.ai.services;

import com.example.jiwalltest.ai.config.AiProperties;
import com.example.jiwalltest.ai.dtos.ObservationAnalysis;
import java.util.List;
import java.util.Map;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

@Component
@Slf4j
@ConditionalOnProperty(prefix = "jiwall.ai", name = "provider", havingValue = "ollama")
public class OllamaObservationAnalyzer implements ObservationAnalyzer {

    private final RestClient restClient;
    private final ObjectMapper objectMapper;
    private final ObservationAnalysisParser parser;
    private final String model;

    public OllamaObservationAnalyzer(
            AiProperties properties,
            ObjectMapper objectMapper,
            ObservationAnalysisParser parser
    ) {
        AiProperties.Ollama config = properties.ollama();
        this.restClient = RestClient.builder().baseUrl(stripTrailingSlash(config.baseUrl())).build();
        this.objectMapper = objectMapper;
        this.parser = parser;
        this.model = config.model();
    }

    @Override
    public ObservationAnalysis analyze(String rawText) {
        long startNanos = System.nanoTime();
        log.debug("Appel Ollama avec le modèle {}", model);
        String requestBody = buildRequestBody(rawText);
        String responseBody;
        try {
            responseBody = restClient.post()
                    .uri("/api/chat")
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(requestBody)
                    .retrieve()
                    .body(String.class);
        } catch (RestClientException exception) {
            throw new AiAnalysisException("Erreur lors de l'appel à Ollama.", exception);
        }

        String content = extractContent(responseBody);
        ObservationAnalysisParser.ParsedAnalysis parsed = parser.parse(content);
        log.debug(
                "Appel Ollama terminé en {} ms (modèle={})",
                (System.nanoTime() - startNanos) / 1_000_000,
                model
        );
        return new ObservationAnalysis(
                parsed.projectCode(),
                parsed.lotCode(),
                parsed.room(),
                parsed.problemNature(),
                parsed.describedAction(),
                parsed.proposedActionType(),
                responseBody,
                "ollama",
                model
        );
    }

    private String buildRequestBody(String rawText) {
        try {
            Map<String, Object> body = Map.of(
                    "model", model,
                    "messages", List.of(
                            Map.of("role", "system", "content", ObservationPrompt.SYSTEM),
                            Map.of("role", "user", "content", rawText)
                    ),
                    "stream", false,
                    "format", "json",
                    "options", Map.of("temperature", 0, "seed", 42)
            );
            return objectMapper.writeValueAsString(body);
        } catch (RuntimeException exception) {
            throw new AiAnalysisException("Impossible de préparer la requête Ollama.", exception);
        }
    }

    private String extractContent(String responseBody) {
        try {
            JsonNode root = objectMapper.readTree(responseBody);
            JsonNode contentNode = root.path("message").get("content");
            if (contentNode == null || contentNode.isNull()) {
                throw new AiAnalysisException("Réponse Ollama invalide : contenu manquant.");
            }
            return contentNode.asString();
        } catch (JacksonException exception) {
            throw new AiAnalysisException("Réponse Ollama illisible.", exception);
        }
    }

    private String stripTrailingSlash(String url) {
        return url.endsWith("/") ? url.substring(0, url.length() - 1) : url;
    }
}
