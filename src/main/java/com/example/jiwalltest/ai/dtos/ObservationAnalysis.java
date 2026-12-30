package com.example.jiwalltest.ai.dtos;

import com.example.jiwalltest.problem.entities.ProblemNature;
import com.example.jiwalltest.problem.entities.ProposedActionType;

public record ObservationAnalysis(
        String projectCode,
        String lotCode,
        String room,
        ProblemNature problemNature,
        String describedAction,
        ProposedActionType proposedActionType,
        String rawResponse,
        String provider,
        String model
) {
}
