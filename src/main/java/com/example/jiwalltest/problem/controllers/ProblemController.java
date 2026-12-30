package com.example.jiwalltest.problem.controllers;

import com.example.jiwalltest.problem.dtos.ProblemDetailDto;
import com.example.jiwalltest.problem.dtos.ProblemSummaryDto;
import com.example.jiwalltest.problem.services.ProblemQueryService;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/problems")
@RequiredArgsConstructor
public class ProblemController {

    private final ProblemQueryService problemQueryService;

    @GetMapping
    public List<ProblemSummaryDto> list() {
        return problemQueryService.listVisibleProblems();
    }

    @GetMapping("/{id}")
    public ProblemDetailDto detail(@PathVariable Long id) {
        return problemQueryService.getProblem(id);
    }
}
