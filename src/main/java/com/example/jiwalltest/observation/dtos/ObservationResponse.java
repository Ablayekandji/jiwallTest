package com.example.jiwalltest.observation.dtos;

import com.example.jiwalltest.observation.entities.ObservationStatus;
import java.time.Instant;

public record ObservationResponse(
        Long id,
        String rawText,
        Long authorId,
        Instant observedAt,
        Instant receivedAt,
        ObservationStatus status,
        Long problemId,
        String clarificationQuestion,
        Long possiblyRelatedProblemId,
        ProposalDto proposal
) {
}
