package com.example.jiwalltest.problem.controllers;

import com.example.jiwalltest.problem.dtos.ProblemDetailDto;
import com.example.jiwalltest.problem.dtos.ProblemSummaryDto;
import com.example.jiwalltest.problem.services.ProblemQueryService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/problems")
@RequiredArgsConstructor
@Tag(name = "Problèmes", description = "Consultation des problèmes et de leur historique")
@SecurityRequirement(name = "bearerAuth")
public class ProblemController {

    private final ProblemQueryService problemQueryService;

    @GetMapping
    @Operation(
            summary = "Lister les problèmes visibles",
            description = "Retourne les problèmes visibles par l'utilisateur courant selon son rôle, "
                    + "ses projets et son organisation."
    )
    public List<ProblemSummaryDto> list() {
        return problemQueryService.listVisibleProblems();
    }

    @GetMapping("/{id}")
    @Operation(
            summary = "Détail et historique d'un problème",
            description = "Retourne le détail d'un problème visible avec la liste chronologique de ses événements."
    )
    public ProblemDetailDto detail(@PathVariable Long id) {
        return problemQueryService.getProblem(id);
    }
}
