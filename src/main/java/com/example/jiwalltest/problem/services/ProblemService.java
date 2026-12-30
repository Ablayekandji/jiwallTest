package com.example.jiwalltest.problem.services;

import com.example.jiwalltest.identity.dtos.OrganizationSummary;
import com.example.jiwalltest.identity.entities.Trade;
import com.example.jiwalltest.identity.entities.UserRole;
import com.example.jiwalltest.problem.dtos.ProblemProcessingCommand;
import com.example.jiwalltest.problem.dtos.ProblemProcessingResult;
import com.example.jiwalltest.problem.entities.Problem;
import com.example.jiwalltest.problem.entities.ProblemEvent;
import com.example.jiwalltest.problem.entities.ProblemEventType;
import com.example.jiwalltest.problem.entities.ProblemNature;
import com.example.jiwalltest.problem.entities.ProblemStatus;
import com.example.jiwalltest.problem.entities.ProposedActionType;
import com.example.jiwalltest.problem.repositories.ProblemEventRepository;
import com.example.jiwalltest.problem.repositories.ProblemRepository;
import com.example.jiwalltest.project.dtos.ResolvedLocation;
import com.example.jiwalltest.project.services.LocationResolver;
import com.example.jiwalltest.project.services.ProjectService;
import com.example.jiwalltest.shared.text.TextMatcher;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Slf4j
public class ProblemService {

    private static final String NO_PROJECT_QUESTION =
            "À quel projet cette observation se rapporte-t-elle ?";

    private final ProblemRepository problemRepository;
    private final ProblemEventRepository problemEventRepository;
    private final ProjectService projectService;
    private final LocationResolver locationResolver;

    @Transactional
    public ProblemProcessingResult processObservation(ProblemProcessingCommand command) {
        Optional<ResolvedLocation> resolvedLocation = locationResolver.resolve(command.rawText());
        if (resolvedLocation.isEmpty()) {
            log.info("Observation {} sans projet identifiable : clarification demandée", command.observationId());
            return new ProblemProcessingResult(null, true, NO_PROJECT_QUESTION, null);
        }
        ResolvedLocation location = resolvedLocation.get();

        ProblemNature effectiveNature = resolveNature(command);
        ProposedActionType effectiveAction = resolveActionType(command);
        log.debug(
                "Observation {} : projet={}, lot={}, nature={}, action={}",
                command.observationId(),
                location.projectId(),
                location.lotId(),
                effectiveNature,
                effectiveAction
        );

        if (location.lotId() == null) {
            return createProblemNeedingClarification(command, location, effectiveNature);
        }

        Long organizationIdFilter = command.authorRole() == UserRole.EXTERNAL_PROVIDER
                ? command.authorOrganizationId()
                : null;
        List<Problem> candidates = problemRepository.findAttachmentCandidates(
                location.projectId(),
                location.lotId(),
                command.room(),
                effectiveNature,
                organizationIdFilter,
                ProblemStatus.RESOLVED
        );
        if (candidates.isEmpty()) {
            return createProblemFromObservation(command, location, effectiveNature);
        }
        return attachToProblem(candidates.getFirst(), command, effectiveNature, effectiveAction);
    }

    private ProblemNature resolveNature(ProblemProcessingCommand command) {
        String text = TextMatcher.normalizeLower(command.rawText());
        if (text.contains("infiltration")) {
            return ProblemNature.INFILTRATION;
        }
        if (text.contains("fuite")) {
            return ProblemNature.LEAK;
        }
        if (command.problemNature() != null && command.problemNature() != ProblemNature.OTHER) {
            return command.problemNature();
        }
        return null;
    }

    private ProposedActionType resolveActionType(ProblemProcessingCommand command) {
        String text = TextMatcher.normalizeLower(command.rawText());
        if (containsAny(
                text,
                "toujours pas",
                "toujours la",
                "toujours present",
                "toujours presente",
                "pas regl",
                "pas encore",
                "toujours en cours",
                "persiste"
        )) {
            return ProposedActionType.STILL_PRESENT;
        }
        if (containsAny(
                text,
                "est resolu",
                "est resolue",
                "c'est resolu",
                "c'est resolue",
                "resolution confirmee",
                "plus de fuite",
                "plus d'infiltration",
                "est regle",
                "est reglee"
        )) {
            return ProposedActionType.RESOLUTION_CONFIRMATION;
        }
        if (containsAny(
                text,
                "intervention terminee",
                "intervention est terminee",
                "joint refait",
                "travaux termines",
                "reparation terminee",
                "a repare",
                "est repare",
                "est reparee",
                "a refait",
                "a ete repare",
                "a ete refaite"
        )) {
            return ProposedActionType.INTERVENTION_DECLARED;
        }
        if (command.proposedActionType() == ProposedActionType.STILL_PRESENT) {
            return ProposedActionType.STILL_PRESENT;
        }
        return ProposedActionType.REPORT;
    }

    private ProblemProcessingResult createProblemFromObservation(
            ProblemProcessingCommand command,
            ResolvedLocation location,
            ProblemNature effectiveNature
    ) {
        Instant now = Instant.now();
        Problem problem = new Problem();
        problem.setProjectId(location.projectId());
        problem.setLotId(location.lotId());
        problem.setRoom(command.room());
        problem.setProblemNature(effectiveNature);
        problem.setStatus(ProblemStatus.OPEN);
        problem.setCreatedAt(now);
        problem.setUpdatedAt(now);
        Problem saved = problemRepository.save(problem);
        log.info(
                "Problème {} créé (OPEN, projet={}, lot={}) depuis l'observation {}",
                saved.getId(),
                location.projectId(),
                location.lotId(),
                command.observationId()
        );

        problemEventRepository.save(event(
                saved.getId(),
                ProblemEventType.PROBLEM_CREATED,
                command.authorId(),
                command.observedAt(),
                now,
                "Problème créé à partir de l'observation : " + command.rawText(),
                command.observationId(),
                null,
                null,
                ProblemStatus.OPEN
        ));
        ensureConcernedOrganizations(saved, effectiveNature, now);
        return new ProblemProcessingResult(saved.getId(), false, null, null);
    }

    private ProblemProcessingResult createProblemNeedingClarification(
            ProblemProcessingCommand command,
            ResolvedLocation location,
            ProblemNature effectiveNature
    ) {
        Instant now = Instant.now();
        Problem problem = new Problem();
        problem.setProjectId(location.projectId());
        problem.setLotId(null);
        problem.setRoom(command.room());
        problem.setProblemNature(effectiveNature);
        problem.setStatus(ProblemStatus.NEEDS_CLARIFICATION);
        problem.setCreatedAt(now);
        problem.setUpdatedAt(now);
        Problem saved = problemRepository.save(problem);
        log.info(
                "Problème {} créé en NEEDS_CLARIFICATION (projet={}) depuis l'observation {}",
                saved.getId(),
                location.projectId(),
                command.observationId()
        );

        String question = buildClarificationQuestion(command.room());
        problemEventRepository.saveAll(List.of(
                event(
                        saved.getId(),
                        ProblemEventType.PROBLEM_CREATED,
                        command.authorId(),
                        command.observedAt(),
                        now,
                        "Problème créé en attente de clarification : " + command.rawText(),
                        command.observationId(),
                        null,
                        null,
                        ProblemStatus.NEEDS_CLARIFICATION
                ),
                event(
                        saved.getId(),
                        ProblemEventType.CLARIFICATION_REQUESTED,
                        null,
                        command.observedAt(),
                        now,
                        "Clarification demandée : " + question,
                        command.observationId(),
                        null,
                        null,
                        null
                )
        ));

        Long possiblyRelatedProblemId = problemRepository.findPossibleRelatedCandidates(
                        location.projectId(),
                        saved.getId(),
                        command.room(),
                        effectiveNature,
                        ProblemStatus.RESOLVED
                ).stream()
                .findFirst()
                .map(Problem::getId)
                .orElse(null);
        if (possiblyRelatedProblemId != null) {
            log.info(
                    "Lien possible détecté : le problème {} pourrait être lié au problème {}",
                    saved.getId(),
                    possiblyRelatedProblemId
            );
        }

        return new ProblemProcessingResult(saved.getId(), true, question, possiblyRelatedProblemId);
    }

    private ProblemProcessingResult attachToProblem(
            Problem problem,
            ProblemProcessingCommand command,
            ProblemNature effectiveNature,
            ProposedActionType effectiveAction
    ) {
        Instant now = Instant.now();
        ProblemStatus previousStatus = problem.getStatus();
        ProblemStatus newStatus = previousStatus;
        ProblemEventType eventType;
        String description;
        boolean internalAuthor = isInternal(command.authorRole());

        if (effectiveAction == ProposedActionType.RESOLUTION_CONFIRMATION && internalAuthor) {
            newStatus = ProblemStatus.RESOLVED;
            eventType = ProblemEventType.RESOLUTION_CONFIRMED;
            description = "Résolution confirmée : " + command.rawText();
            problem.setResolvedAt(now);
            problem.setResolvedById(command.authorId());
        } else if (effectiveAction == ProposedActionType.INTERVENTION_DECLARED
                || (effectiveAction == ProposedActionType.RESOLUTION_CONFIRMATION && !internalAuthor)) {
            newStatus = ProblemStatus.INTERVENTION_DECLARED;
            eventType = ProblemEventType.INTERVENTION_DECLARED;
            description = "Intervention déclarée : " + command.rawText();
        } else if (effectiveAction == ProposedActionType.STILL_PRESENT && internalAuthor) {
            if (previousStatus == ProblemStatus.INTERVENTION_DECLARED) {
                newStatus = ProblemStatus.OPEN;
                eventType = ProblemEventType.RESOLUTION_DISPUTED;
                description = "Résolution contestée : " + command.rawText();
            } else {
                eventType = ProblemEventType.OBSERVATION_ATTACHED;
                description = "Observation rattachée : " + command.rawText();
            }
        } else {
            eventType = ProblemEventType.OBSERVATION_ATTACHED;
            description = "Observation rattachée : " + command.rawText();
        }

        problem.setStatus(newStatus);
        problem.setUpdatedAt(now);
        if (newStatus != ProblemStatus.RESOLVED) {
            problem.setResolvedAt(null);
            problem.setResolvedById(null);
        }
        Problem saved = problemRepository.save(problem);
        log.info(
                "Observation {} rattachée au problème {} : {} ({} -> {})",
                command.observationId(),
                saved.getId(),
                eventType,
                previousStatus,
                newStatus
        );

        problemEventRepository.save(event(
                saved.getId(),
                eventType,
                command.authorId(),
                command.observedAt(),
                now,
                description,
                command.observationId(),
                null,
                previousStatus,
                newStatus
        ));
        ProblemNature natureForOrganizations = effectiveNature != null
                ? effectiveNature
                : saved.getProblemNature();
        ensureConcernedOrganizations(saved, natureForOrganizations, now);

        return new ProblemProcessingResult(saved.getId(), false, null, null);
    }

    private void ensureConcernedOrganizations(Problem problem, ProblemNature nature, Instant now) {
        if (problem.getLotId() == null || nature == null) {
            return;
        }
        Trade trade = tradeFor(nature);
        if (trade == null) {
            return;
        }

        List<OrganizationSummary> organizations =
                projectService.findExternalOrganizationsByTrade(problem.getProjectId(), trade);
        if (organizations.isEmpty()) {
            return;
        }

        Set<Long> concernedOrganizationIds = problem.getConcernedOrganizationIds();
        List<ProblemEvent> events = new ArrayList<>();
        for (OrganizationSummary organization : organizations) {
            if (concernedOrganizationIds.add(organization.id())) {
                log.info(
                        "Organisation {} ({}) ajoutée automatiquement au problème {}",
                        organization.name(),
                        organization.id(),
                        problem.getId()
                );
                events.add(event(
                        problem.getId(),
                        ProblemEventType.ORGANIZATION_ADDED,
                        null,
                        now,
                        now,
                        "Organisation ajoutée automatiquement : " + organization.name() + ".",
                        null,
                        organization.id(),
                        null,
                        null
                ));
            }
        }
        if (!events.isEmpty()) {
            problemRepository.save(problem);
            problemEventRepository.saveAll(events);
        }
    }

    private Trade tradeFor(ProblemNature nature) {
        return switch (nature) {
            case INFILTRATION, LEAK -> Trade.PLUMBING;
            case OTHER -> null;
        };
    }

    private boolean isInternal(UserRole role) {
        return role == UserRole.INTERNAL_ENGINEER || role == UserRole.ADMIN;
    }

    private boolean containsAny(String text, String... values) {
        for (String value : values) {
            if (text.contains(value)) {
                return true;
            }
        }
        return false;
    }

    private String buildClarificationQuestion(String room) {
        String roomPart = room == null ? "" : " (pièce : " + room + ")";
        return "Dans quel lot cette observation" + roomPart + " a-t-elle été constatée ?";
    }

    private ProblemEvent event(
            Long problemId,
            ProblemEventType eventType,
            Long actorId,
            Instant occurredAt,
            Instant recordedAt,
            String description,
            Long relatedObservationId,
            Long relatedOrganizationId,
            ProblemStatus previousStatus,
            ProblemStatus newStatus
    ) {
        ProblemEvent event = new ProblemEvent();
        event.setProblemId(problemId);
        event.setEventType(eventType);
        event.setActorId(actorId);
        event.setOccurredAt(occurredAt);
        event.setRecordedAt(recordedAt);
        event.setDescription(description);
        event.setRelatedObservationId(relatedObservationId);
        event.setRelatedOrganizationId(relatedOrganizationId);
        event.setPreviousStatus(previousStatus);
        event.setNewStatus(newStatus);
        return event;
    }
}
