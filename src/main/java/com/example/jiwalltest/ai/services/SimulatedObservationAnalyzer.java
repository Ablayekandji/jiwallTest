package com.example.jiwalltest.ai.services;

import com.example.jiwalltest.ai.dtos.ObservationAnalysis;
import com.example.jiwalltest.problem.entities.ProblemNature;
import com.example.jiwalltest.problem.entities.ProposedActionType;
import java.text.Normalizer;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;
import tools.jackson.databind.ObjectMapper;

@Component
@RequiredArgsConstructor
@Slf4j
@ConditionalOnProperty(prefix = "jiwall.ai", name = "provider", havingValue = "simulated", matchIfMissing = true)
public class SimulatedObservationAnalyzer implements ObservationAnalyzer {

    private static final Pattern LOT_PATTERN = Pattern.compile("\\b([a-z]\\d{3})\\b");

    private final ObjectMapper objectMapper;

    @Override
    public ObservationAnalysis analyze(String rawText) {
        log.debug("Analyse simulée de l'observation (modèle rules-v1)");
        String normalized = normalize(rawText);
        String projectCode = extractProject(normalized);
        String lotCode = extractLot(normalized);
        String room = extractRoom(normalized);
        ProblemNature nature = extractNature(normalized);
        ProposedActionType actionType = extractActionType(normalized);
        String describedAction = describeAction(actionType);

        SimulatedPayload payload = new SimulatedPayload(
                projectCode,
                lotCode,
                room,
                nature,
                describedAction,
                actionType
        );
        String rawResponse = objectMapper.writeValueAsString(payload);

        return new ObservationAnalysis(
                projectCode,
                lotCode,
                room,
                nature,
                describedAction,
                actionType,
                rawResponse,
                "simulated",
                "rules-v1"
        );
    }

    private String normalize(String text) {
        return Normalizer.normalize(text, Normalizer.Form.NFD)
                .replaceAll("\\p{M}", "")
                .toLowerCase(Locale.ROOT);
    }

    private String extractProject(String normalized) {
        if (normalized.contains("aloe")) {
            return "ALOE";
        }
        if (normalized.contains("baobab")) {
            return "BAOBAB";
        }
        return null;
    }

    private String extractLot(String normalized) {
        Matcher matcher = LOT_PATTERN.matcher(normalized);
        return matcher.find() ? matcher.group(1).toUpperCase(Locale.ROOT) : null;
    }

    private String extractRoom(String normalized) {
        if (normalized.contains("salle de bain")) {
            return "salle de bain";
        }
        if (normalized.contains("salle d'eau") || normalized.contains("salle d eau")) {
            return "salle d'eau";
        }
        if (normalized.contains("cuisine")) {
            return "cuisine";
        }
        if (normalized.contains("chambre")) {
            return "chambre";
        }
        if (normalized.contains("salon")) {
            return "salon";
        }
        if (normalized.contains("toilette") || normalized.contains("wc")) {
            return "toilettes";
        }
        return null;
    }

    private ProblemNature extractNature(String normalized) {
        if (normalized.contains("infiltration")) {
            return ProblemNature.INFILTRATION;
        }
        if (normalized.contains("fuite")) {
            return ProblemNature.LEAK;
        }
        return null;
    }

    private ProposedActionType extractActionType(String normalized) {
        if (containsAny(normalized, "toujours pas", "toujours la", "toujours present",
                "toujours presente", "pas regl", "toujours en cours")) {
            return ProposedActionType.STILL_PRESENT;
        }
        if (containsAny(normalized, "intervention terminee", "intervention est terminee",
                "joint refait", "reparation terminee", "travaux termines")) {
            return ProposedActionType.INTERVENTION_DECLARED;
        }
        if (containsAny(normalized, "resolu", "resolue", "regle", "reglee")) {
            return ProposedActionType.RESOLUTION_CONFIRMATION;
        }
        return ProposedActionType.REPORT;
    }

    private boolean containsAny(String text, String... values) {
        for (String value : values) {
            if (text.contains(value)) {
                return true;
            }
        }
        return false;
    }

    private String describeAction(ProposedActionType actionType) {
        return switch (actionType) {
            case REPORT -> "Signalement ou demande d'intervention";
            case STILL_PRESENT -> "Constat que le problème persiste";
            case INTERVENTION_DECLARED -> "Intervention déclarée terminée";
            case RESOLUTION_CONFIRMATION -> "Résolution confirmée";
            case OTHER -> "Action non précisée";
        };
    }

    private record SimulatedPayload(
            String projectCode,
            String lotCode,
            String room,
            ProblemNature problemNature,
            String describedAction,
            ProposedActionType proposedActionType
    ) {
    }
}
