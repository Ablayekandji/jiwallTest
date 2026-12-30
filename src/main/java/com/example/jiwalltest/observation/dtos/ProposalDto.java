package com.example.jiwalltest.observation.dtos;

import com.example.jiwalltest.problem.entities.ProblemNature;
import com.example.jiwalltest.problem.entities.ProposedActionType;
import java.time.Instant;

public record ProposalDto(
        String provider,
        String model,
        String projectCode,
        String lotCode,
        String room,
        ProblemNature problemNature,
        String describedAction,
        ProposedActionType proposedActionType,
        Instant createdAt
) {
}
