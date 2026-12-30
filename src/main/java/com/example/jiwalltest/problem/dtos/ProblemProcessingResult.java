package com.example.jiwalltest.problem.dtos;

public record ProblemProcessingResult(
        Long problemId,
        boolean needsClarification,
        String clarificationQuestion,
        Long possiblyRelatedProblemId
) {
}
