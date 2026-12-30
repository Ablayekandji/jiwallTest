package com.example.jiwalltest.ai.services;

import com.example.jiwalltest.ai.config.AiProperties;
import com.example.jiwalltest.ai.dtos.ObservationAnalysis;
import java.util.List;
import java.util.Map;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

@Component
@Slf4j
@ConditionalOnProperty(prefix = "jiwall.ai", name = "provider", havingValue = "deepseek")
public class DeepSeekObservationAnalyzer implements ObservationAnalyzer {

    private final RestClient restClient;
    private final ObjectMapper objectMapper;
    private final ObservationAnalysisParser parser;
    private final String apiKey;
    private final String model;

    public DeepSeekObservationAnalyzer(
            AiProperties properties,
            ObjectMapper objectMapper,
            ObservationAnalysisParser parser
    ) {
        AiProperties.DeepSeek config = properties.deepseek();
        this.restClient = RestClient.builder().baseUrl(stripTrailingSlash(config.baseUrl())).build();
        this.objectMapper = objectMapper;
        this.parser = parser;
        this.apiKey = config.apiKey();
        this.model = config.model();
    }

    @Override
    public ObservationAnalysis analyze(String rawText) {
        long startNanos = System.nanoTime();
        log.debug("Appel DeepSeek avec le modèle {}", model);
        String requestBody = buildRequestBody(rawText);
        String responseBody;
        try {
            responseBody = restClient.post()
                    .uri("/chat/completions")
                    .header(HttpHeaders.AUTHORIZATION, "Bearer " + apiKey)
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(requestBody)
                    .retrieve()
                    .body(String.class);
        } catch (RestClientException exception) {
            throw new AiAnalysisException("Erreur lors de l'appel à DeepSeek.", exception);
        }

        String content = extractContent(responseBody);
        ObservationAnalysisParser.ParsedAnalysis parsed = parser.parse(content);
        log.debug(
                "Appel DeepSeek terminé en {} ms (modèle={})",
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
                "deepseek",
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
                    "temperature", 0,
                    "stream", false,
                    "response_format", Map.of("type", "json_object"),
                    "thinking", Map.of("type", "disabled")
            );
            return objectMapper.writeValueAsString(body);
        } catch (RuntimeException exception) {
            throw new AiAnalysisException("Impossible de préparer la requête DeepSeek.", exception);
        }
    }

    private String extractContent(String responseBody) {
        try {
            JsonNode root = objectMapper.readTree(responseBody);
            JsonNode choices = root.get("choices");
            if (choices == null || !choices.isArray() || choices.size() == 0) {
                throw new AiAnalysisException("Réponse DeepSeek invalide : aucun choix retourné.");
            }
            JsonNode contentNode = choices.get(0).path("message").get("content");
            if (contentNode == null || contentNode.isNull()) {
                throw new AiAnalysisException("Réponse DeepSeek invalide : contenu manquant.");
            }
            return contentNode.asString();
        } catch (JacksonException exception) {
            throw new AiAnalysisException("Réponse DeepSeek illisible.", exception);
        }
    }

    private String stripTrailingSlash(String url) {
        return url.endsWith("/") ? url.substring(0, url.length() - 1) : url;
    }
}
