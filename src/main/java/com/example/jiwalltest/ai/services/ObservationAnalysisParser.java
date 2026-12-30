package com.example.jiwalltest.ai.services;

import com.example.jiwalltest.problem.entities.ProblemNature;
import com.example.jiwalltest.problem.entities.ProposedActionType;
import java.util.Locale;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

@Component
@RequiredArgsConstructor
public class ObservationAnalysisParser {

    private final ObjectMapper objectMapper;

    public ParsedAnalysis parse(String content) {
        if (content == null || content.isBlank()) {
            throw new AiAnalysisException("Réponse IA vide.");
        }
        String json = extractJsonObject(content);
        try {
            JsonNode root = objectMapper.readTree(json);
            return new ParsedAnalysis(
                    code(root, "projectCode"),
                    code(root, "lotCode"),
                    text(root, "room"),
                    nature(text(root, "problemNature")),
                    text(root, "describedAction"),
                    actionType(text(root, "proposedActionType"))
            );
        } catch (JacksonException exception) {
            throw new AiAnalysisException("Impossible d'analyser la réponse JSON de l'IA.", exception);
        }
    }

    private String extractJsonObject(String content) {
        int start = content.indexOf('{');
        int end = content.lastIndexOf('}');
        if (start < 0 || end <= start) {
            throw new AiAnalysisException("La réponse de l'IA ne contient pas d'objet JSON valide.");
        }
        return content.substring(start, end + 1);
    }

    private String code(JsonNode root, String field) {
        String value = text(root, field);
        return value == null ? null : value.toUpperCase(Locale.ROOT);
    }

    private String text(JsonNode root, String field) {
        JsonNode node = root.get(field);
        if (node == null || node.isNull()) {
            return null;
        }
        String value = node.asString().trim();
        return value.isEmpty() ? null : value;
    }

    private ProblemNature nature(String value) {
        if (value == null) {
            return null;
        }
        return switch (value.toUpperCase(Locale.ROOT)) {
            case "INFILTRATION" -> ProblemNature.INFILTRATION;
            case "LEAK", "FUITE" -> ProblemNature.LEAK;
            default -> ProblemNature.OTHER;
        };
    }

    private ProposedActionType actionType(String value) {
        if (value == null) {
            return ProposedActionType.OTHER;
        }
        String normalized = value.toUpperCase(Locale.ROOT).replace(' ', '_').replace('-', '_');
        try {
            return ProposedActionType.valueOf(normalized);
        } catch (IllegalArgumentException exception) {
            return ProposedActionType.OTHER;
        }
    }

    public record ParsedAnalysis(
            String projectCode,
            String lotCode,
            String room,
            ProblemNature problemNature,
            String describedAction,
            ProposedActionType proposedActionType
    ) {
    }
}
