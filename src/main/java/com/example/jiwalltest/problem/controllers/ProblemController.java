package com.example.jiwalltest.problem.controllers;

import com.example.jiwalltest.problem.dtos.ProblemDetailDto;
import com.example.jiwalltest.problem.dtos.ProblemSummaryDto;
import com.example.jiwalltest.problem.services.ProblemOrganizationService;
import com.example.jiwalltest.problem.services.ProblemQueryService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/problems")
@RequiredArgsConstructor
@Tag(name = "Problèmes", description = "Consultation des problèmes et de leur historique")
@SecurityRequirement(name = "bearerAuth")
public class ProblemController {

    private final ProblemQueryService problemQueryService;
    private final ProblemOrganizationService problemOrganizationService;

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

    @PostMapping("/{id}/organizations/{organizationId}")
    @Operation(
            summary = "Ajouter une organisation concernée",
            description = "Ajoute une organisation externe du projet au problème. "
                    + "Réservé aux ingénieurs internes affectés au projet et aux administrateurs."
    )
    public ProblemDetailDto addOrganization(
            @PathVariable Long id,
            @PathVariable Long organizationId
    ) {
        problemOrganizationService.addOrganization(id, organizationId);
        return problemQueryService.getProblem(id);
    }

    @DeleteMapping("/{id}/organizations/{organizationId}")
    @Operation(
            summary = "Retirer une organisation concernée",
            description = "Retire une organisation externe du problème. "
                    + "Réservé aux ingénieurs internes affectés au projet et aux administrateurs."
    )
    public ProblemDetailDto removeOrganization(
            @PathVariable Long id,
            @PathVariable Long organizationId
    ) {
        problemOrganizationService.removeOrganization(id, organizationId);
        return problemQueryService.getProblem(id);
    }
}
