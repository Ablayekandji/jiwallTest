package com.example.jiwalltest.problem.services;

import com.example.jiwalltest.identity.dtos.OrganizationSummary;
import com.example.jiwalltest.identity.security.JiwallUserDetails;
import com.example.jiwalltest.identity.services.CurrentUserService;
import com.example.jiwalltest.identity.services.OrganizationService;
import com.example.jiwalltest.identity.services.UserService;
import com.example.jiwalltest.problem.dtos.ProblemDetailDto;
import com.example.jiwalltest.problem.dtos.ProblemEventDto;
import com.example.jiwalltest.problem.dtos.ProblemSummaryDto;
import com.example.jiwalltest.problem.entities.Problem;
import com.example.jiwalltest.problem.entities.ProblemEvent;
import com.example.jiwalltest.problem.repositories.ProblemEventRepository;
import com.example.jiwalltest.problem.repositories.ProblemRepository;
import com.example.jiwalltest.project.dtos.LotSummary;
import com.example.jiwalltest.project.dtos.ProjectSummary;
import com.example.jiwalltest.project.services.ProjectService;
import com.example.jiwalltest.shared.errors.ResourceNotFoundException;
import java.util.Collection;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Slf4j
public class ProblemQueryService {

    private final ProblemRepository problemRepository;
    private final ProblemEventRepository problemEventRepository;
    private final ProblemAccessService problemAccessService;
    private final CurrentUserService currentUserService;
    private final ProjectService projectService;
    private final OrganizationService organizationService;
    private final UserService userService;

    @Transactional(readOnly = true)
    public List<ProblemSummaryDto> listVisibleProblems() {
        JiwallUserDetails user = currentUserService.getCurrentUser();
        List<Problem> problems = findVisibleProblems(user);
        if (problems.isEmpty()) {
            log.debug("Aucun problème visible pour l'utilisateur {}", user.getUserId());
            return List.of();
        }

        LookupReferences references = loadReferences(problems);
        List<ProblemSummaryDto> result = problems.stream()
                .map(problem -> toSummary(problem, references))
                .toList();
        log.debug("{} problème(s) visible(s) pour l'utilisateur {}", result.size(), user.getUserId());
        return result;
    }

    @Transactional(readOnly = true)
    public ProblemDetailDto getProblem(Long problemId) {
        JiwallUserDetails user = currentUserService.getCurrentUser();
        Problem problem = problemRepository.findById(problemId)
                .orElseThrow(() -> new ResourceNotFoundException("Problème introuvable."));
        if (!problemAccessService.canRead(user, problem)) {
            throw new AccessDeniedException("Accès refusé.");
        }

        LookupReferences references = loadReferences(List.of(problem));
        List<ProblemEvent> events = problemEventRepository.findByProblemIdOrderByIdAsc(problemId);
        Set<Long> actorIds = events.stream()
                .map(ProblemEvent::getActorId)
                .filter(Objects::nonNull)
                .collect(Collectors.toSet());
        Map<Long, String> actorNames = userService.findFullNamesByIds(actorIds);
        List<ProblemEventDto> eventDtos = events.stream()
                .map(event -> toEventDto(event, actorNames))
                .toList();

        log.debug("Détail du problème {} consulté par l'utilisateur {}", problemId, user.getUserId());
        ProblemSummaryDto summary = toSummary(problem, references);
        return new ProblemDetailDto(
                summary.id(),
                summary.project(),
                summary.lot(),
                summary.room(),
                summary.problemNature(),
                summary.status(),
                summary.concernedOrganizations(),
                summary.createdAt(),
                summary.updatedAt(),
                summary.resolvedAt(),
                summary.resolvedById(),
                eventDtos
        );
    }

    private List<Problem> findVisibleProblems(JiwallUserDetails user) {
        Set<Long> projectIds = user.getProjectIds();
        return switch (user.getRole()) {
            case ADMIN -> problemRepository.findAllWithOrganizations();
            case INTERNAL_ENGINEER -> projectIds.isEmpty()
                    ? List.of()
                    : problemRepository.findVisibleToInternal(projectIds);
            case EXTERNAL_PROVIDER -> projectIds.isEmpty()
                    ? List.of()
                    : problemRepository.findVisibleToExternal(projectIds, user.getOrganizationId());
        };
    }

    private LookupReferences loadReferences(Collection<Problem> problems) {
        Set<Long> projectIds = problems.stream()
                .map(Problem::getProjectId)
                .filter(Objects::nonNull)
                .collect(Collectors.toSet());
        Set<Long> lotIds = problems.stream()
                .map(Problem::getLotId)
                .filter(Objects::nonNull)
                .collect(Collectors.toSet());
        Set<Long> organizationIds = problems.stream()
                .flatMap(problem -> problem.getConcernedOrganizationIds().stream())
                .collect(Collectors.toSet());

        Map<Long, ProjectSummary> projects = projectService.findProjectSummariesByIds(projectIds).stream()
                .collect(Collectors.toMap(ProjectSummary::id, Function.identity()));
        Map<Long, LotSummary> lots = projectService.findLotSummariesByIds(lotIds).stream()
                .collect(Collectors.toMap(LotSummary::id, Function.identity()));
        Map<Long, OrganizationSummary> organizations =
                organizationService.findSummariesByIds(organizationIds).stream()
                        .collect(Collectors.toMap(OrganizationSummary::id, Function.identity()));

        return new LookupReferences(projects, lots, organizations);
    }

    private ProblemSummaryDto toSummary(Problem problem, LookupReferences references) {
        LotSummary lot = problem.getLotId() == null ? null : references.lots().get(problem.getLotId());
        List<OrganizationSummary> organizations = problem.getConcernedOrganizationIds().stream()
                .map(references.organizations()::get)
                .filter(Objects::nonNull)
                .sorted(Comparator.comparing(OrganizationSummary::name))
                .toList();
        return new ProblemSummaryDto(
                problem.getId(),
                references.projects().get(problem.getProjectId()),
                lot,
                problem.getRoom(),
                problem.getProblemNature(),
                problem.getStatus(),
                organizations,
                problem.getCreatedAt(),
                problem.getUpdatedAt(),
                problem.getResolvedAt(),
                problem.getResolvedById()
        );
    }

    private ProblemEventDto toEventDto(ProblemEvent event, Map<Long, String> actorNames) {
        String actorName = event.getActorId() == null ? null : actorNames.get(event.getActorId());
        return new ProblemEventDto(
                event.getId(),
                event.getEventType(),
                event.getActorId(),
                actorName,
                event.getOccurredAt(),
                event.getRecordedAt(),
                event.getDescription(),
                event.getRelatedObservationId(),
                event.getRelatedOrganizationId(),
                event.getPreviousStatus(),
                event.getNewStatus()
        );
    }

    private record LookupReferences(
            Map<Long, ProjectSummary> projects,
            Map<Long, LotSummary> lots,
            Map<Long, OrganizationSummary> organizations
    ) {
    }
}
