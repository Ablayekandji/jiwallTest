package com.example.jiwalltest.observation.services;

import com.example.jiwalltest.ai.dtos.ObservationAnalysis;
import com.example.jiwalltest.ai.services.ObservationAnalyzer;
import com.example.jiwalltest.identity.security.JiwallUserDetails;
import com.example.jiwalltest.identity.services.CurrentUserService;
import com.example.jiwalltest.identity.services.ProjectAccessService;
import com.example.jiwalltest.observation.dtos.CreateObservationRequest;
import com.example.jiwalltest.observation.dtos.ObservationResponse;
import com.example.jiwalltest.observation.entities.Observation;
import com.example.jiwalltest.problem.services.ProblemAccessService;
import com.example.jiwalltest.project.dtos.ResolvedLocation;
import com.example.jiwalltest.project.services.LocationResolver;
import java.util.Optional;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
@Slf4j
public class ObservationService {

    private final ObservationPersistenceService persistenceService;
    private final ObservationAnalyzer analyzer;
    private final CurrentUserService currentUserService;
    private final LocationResolver locationResolver;
    private final ProjectAccessService projectAccessService;
    private final ProblemAccessService problemAccessService;
    private final ObservationMapper mapper;

    public ObservationResponse create(CreateObservationRequest request) {
        JiwallUserDetails author = currentUserService.getCurrentUser();
        log.info("Réception d'une observation par l'utilisateur {}", author.getUserId());
        Optional<ResolvedLocation> location = locationResolver.resolve(request.text());
        if (location.isPresent() && !projectAccessService.canAccess(author, location.get().projectId())) {
            log.warn(
                    "Accès refusé à la soumission d'une observation par l'utilisateur {} pour le projet {}",
                    author.getUserId(),
                    location.get().projectId()
            );
            throw new AccessDeniedException("Accès refusé.");
        }

        Observation observation = persistenceService.createReceived(
                request.text(),
                author.getUserId(),
                request.observedAt()
        );

        ObservationAnalysis analysis;
        try {
            analysis = analyzer.analyze(observation.getRawText());
        } catch (Exception exception) {
            log.warn("Échec de l'analyse IA de l'observation {}", observation.getId(), exception);
            Observation failed = persistenceService.markAiFailed(observation.getId());
            return mapper.toResponse(failed, null, false);
        }

        ObservationPersistenceService.ProcessedObservation processed =
                persistenceService.processAnalysis(observation.getId(), analysis, author);
        boolean exposeRelated = problemAccessService.canRead(
                author,
                processed.observation().getPossiblyRelatedProblemId()
        );
        log.info(
                "Observation {} traitée : statut={}, problème={}",
                processed.observation().getId(),
                processed.observation().getProcessingStatus(),
                processed.observation().getProblemId()
        );
        return mapper.toResponse(processed.observation(), processed.proposal(), exposeRelated);
    }
}
