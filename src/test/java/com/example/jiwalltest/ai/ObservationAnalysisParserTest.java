package com.example.jiwalltest.ai;

import com.example.jiwalltest.ai.services.AiAnalysisException;
import com.example.jiwalltest.ai.services.ObservationAnalysisParser;
import com.example.jiwalltest.problem.entities.ProblemNature;
import com.example.jiwalltest.problem.entities.ProposedActionType;
import org.junit.jupiter.api.Test;
import tools.jackson.databind.ObjectMapper;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

class ObservationAnalysisParserTest {

    private final ObservationAnalysisParser parser = new ObservationAnalysisParser(new ObjectMapper());

    @Test
    void analyseUneReponseJsonEntoureeDeBalisesMarkdown() {
        String content = """
                ```json
                {
                  "projectCode": "aloe",
                  "lotCode": null,
                  "room": "salle de bain",
                  "problemNature": "LEAK",
                  "describedAction": "Fuite constatée",
                  "proposedActionType": "REPORT"
                }
                ```
                """;

        ObservationAnalysisParser.ParsedAnalysis parsed = parser.parse(content);

        assertEquals("ALOE", parsed.projectCode());
        assertNull(parsed.lotCode());
        assertEquals("salle de bain", parsed.room());
        assertEquals(ProblemNature.LEAK, parsed.problemNature());
        assertEquals("Fuite constatée", parsed.describedAction());
        assertEquals(ProposedActionType.REPORT, parsed.proposedActionType());
    }

    @Test
    void tolereLesChampsAbsentsEtValeursInconnues() {
        ObservationAnalysisParser.ParsedAnalysis parsed = parser.parse(
                "{\"problemNature\":\"INCONNUE\",\"proposedActionType\":\"INCONNU\"}"
        );

        assertNull(parsed.projectCode());
        assertNull(parsed.lotCode());
        assertNull(parsed.room());
        assertEquals(ProblemNature.OTHER, parsed.problemNature());
        assertNull(parsed.describedAction());
        assertEquals(ProposedActionType.OTHER, parsed.proposedActionType());
    }

    @Test
    void refuseUneReponseSansObjetJson() {
        assertThrows(AiAnalysisException.class, () -> parser.parse("pas de json ici"));
        assertThrows(AiAnalysisException.class, () -> parser.parse("   "));
    }
}
