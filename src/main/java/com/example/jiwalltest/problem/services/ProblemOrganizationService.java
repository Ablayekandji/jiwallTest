package com.example.jiwalltest.problem.services;

import com.example.jiwalltest.identity.dtos.OrganizationSummary;
import com.example.jiwalltest.identity.entities.OrganizationType;
import com.example.jiwalltest.identity.entities.UserRole;
import com.example.jiwalltest.identity.security.JiwallUserDetails;
import com.example.jiwalltest.identity.services.CurrentUserService;
import com.example.jiwalltest.identity.services.OrganizationService;
import com.example.jiwalltest.identity.services.ProjectAccessService;
import com.example.jiwalltest.problem.entities.Problem;
import com.example.jiwalltest.problem.entities.ProblemEvent;
import com.example.jiwalltest.problem.entities.ProblemEventType;
import com.example.jiwalltest.problem.repositories.ProblemEventRepository;
import com.example.jiwalltest.problem.repositories.ProblemRepository;
import com.example.jiwalltest.project.services.ProjectService;
import com.example.jiwalltest.shared.errors.BusinessRuleException;
import com.example.jiwalltest.shared.errors.ResourceNotFoundException;
import java.time.Instant;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Slf4j
public class ProblemOrganizationService {

    private final ProblemRepository problemRepository;
    private final ProblemEventRepository problemEventRepository;
    private final OrganizationService organizationService;
    private final ProjectService projectService;
    private final ProjectAccessService projectAccessService;
    private final CurrentUserService currentUserService;

    @Transactional
    public void addOrganization(Long problemId, Long organizationId) {
        JiwallUserDetails user = currentUserService.getCurrentUser();
        Problem problem = findProblem(problemId);
        checkCanManageOrganizations(user, problem);

        OrganizationSummary organization = findOrganization(organizationId);
        if (organization.type() != OrganizationType.EXTERNAL) {
            throw new BusinessRuleException("Seule une organisation externe peut être ajoutée à un problème.");
        }
        if (!projectService.organizationOperatesOnProject(problem.getProjectId(), organizationId)) {
            throw new BusinessRuleException("Cette organisation n'intervient pas sur le projet de ce problème.");
        }
        if (!problem.getConcernedOrganizationIds().add(organizationId)) {
            log.debug(
                    "Organisation {} déjà concernée par le problème {} : aucun changement",
                    organizationId,
                    problemId
            );
            return;
        }

        Instant now = Instant.now();
        problem.setUpdatedAt(now);
        problemRepository.save(problem);
        problemEventRepository.save(event(
                problemId,
                ProblemEventType.ORGANIZATION_ADDED,
                user.getUserId(),
                now,
                "Organisation ajoutée : " + organization.name() + ".",
                organizationId
        ));
        log.info(
                "Organisation {} ({}) ajoutée au problème {} par l'utilisateur {}",
                organization.name(),
                organizationId,
                problemId,
                user.getUserId()
        );
    }

    @Transactional
    public void removeOrganization(Long problemId, Long organizationId) {
        JiwallUserDetails user = currentUserService.getCurrentUser();
        Problem problem = findProblem(problemId);
        checkCanManageOrganizations(user, problem);

        OrganizationSummary organization = findOrganization(organizationId);
        if (!problem.getConcernedOrganizationIds().remove(organizationId)) {
            log.debug(
                    "Organisation {} absente du problème {} : aucun changement",
                    organizationId,
                    problemId
            );
            return;
        }

        Instant now = Instant.now();
        problem.setUpdatedAt(now);
        problemRepository.save(problem);
        problemEventRepository.save(event(
                problemId,
                ProblemEventType.ORGANIZATION_REMOVED,
                user.getUserId(),
                now,
                "Organisation retirée : " + organization.name() + ".",
                organizationId
        ));
        log.info(
                "Organisation {} ({}) retirée du problème {} par l'utilisateur {}",
                organization.name(),
                organizationId,
                problemId,
                user.getUserId()
        );
    }

    private Problem findProblem(Long problemId) {
        return problemRepository.findById(problemId)
                .orElseThrow(() -> new ResourceNotFoundException("Problème introuvable."));
    }

    private OrganizationSummary findOrganization(Long organizationId) {
        return organizationService.findSummaryById(organizationId)
                .orElseThrow(() -> new ResourceNotFoundException("Organisation introuvable."));
    }

    private void checkCanManageOrganizations(JiwallUserDetails user, Problem problem) {
        boolean internalRole = user.getRole() == UserRole.ADMIN
                || user.getRole() == UserRole.INTERNAL_ENGINEER;
        if (!internalRole || !projectAccessService.canAccess(user, problem.getProjectId())) {
            log.warn(
                    "Accès refusé à la gestion des organisations du problème {} par l'utilisateur {}",
                    problem.getId(),
                    user.getUserId()
            );
            throw new AccessDeniedException("Accès refusé.");
        }
    }

    private ProblemEvent event(
            Long problemId,
            ProblemEventType eventType,
            Long actorId,
            Instant occurredAt,
            String description,
            Long relatedOrganizationId
    ) {
        ProblemEvent event = new ProblemEvent();
        event.setProblemId(problemId);
        event.setEventType(eventType);
        event.setActorId(actorId);
        event.setOccurredAt(occurredAt);
        event.setRecordedAt(occurredAt);
        event.setDescription(description);
        event.setRelatedOrganizationId(relatedOrganizationId);
        return event;
    }
}
