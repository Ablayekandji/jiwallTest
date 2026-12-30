package com.example.jiwalltest.problem.dtos;

import com.example.jiwalltest.identity.dtos.OrganizationSummary;
import com.example.jiwalltest.problem.entities.ProblemNature;
import com.example.jiwalltest.problem.entities.ProblemStatus;
import com.example.jiwalltest.project.dtos.LotSummary;
import com.example.jiwalltest.project.dtos.ProjectSummary;
import java.time.Instant;
import java.util.List;

public record ProblemDetailDto(
        Long id,
        ProjectSummary project,
        LotSummary lot,
        String room,
        ProblemNature problemNature,
        ProblemStatus status,
        List<OrganizationSummary> concernedOrganizations,
        Instant createdAt,
        Instant updatedAt,
        Instant resolvedAt,
        Long resolvedById,
        List<ProblemEventDto> events
) {
}
