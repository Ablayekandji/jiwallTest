package com.example.jiwalltest.problem.dtos;

import com.example.jiwalltest.identity.entities.UserRole;
import com.example.jiwalltest.problem.entities.ProblemNature;
import com.example.jiwalltest.problem.entities.ProposedActionType;
import java.time.Instant;

public record ProblemProcessingCommand(
        Long observationId,
        Long authorId,
        String authorFullName,
        UserRole authorRole,
        Long authorOrganizationId,
        String rawText,
        Instant observedAt,
        String projectCode,
        String lotCode,
        String room,
        ProblemNature problemNature,
        ProposedActionType proposedActionType,
        String describedAction
) {
}
