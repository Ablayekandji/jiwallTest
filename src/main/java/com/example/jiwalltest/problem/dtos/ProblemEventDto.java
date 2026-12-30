package com.example.jiwalltest.problem.dtos;

import com.example.jiwalltest.problem.entities.ProblemEventType;
import com.example.jiwalltest.problem.entities.ProblemStatus;
import java.time.Instant;

public record ProblemEventDto(
        Long id,
        ProblemEventType eventType,
        Long actorId,
        String actorName,
        Instant occurredAt,
        Instant recordedAt,
        String description,
        Long relatedObservationId,
        Long relatedOrganizationId,
        ProblemStatus previousStatus,
        ProblemStatus newStatus
) {
}
