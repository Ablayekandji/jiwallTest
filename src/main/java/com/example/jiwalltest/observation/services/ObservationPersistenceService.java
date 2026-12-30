package com.example.jiwalltest.observation.services;

import com.example.jiwalltest.ai.dtos.ObservationAnalysis;
import com.example.jiwalltest.identity.security.JiwallUserDetails;
import com.example.jiwalltest.observation.entities.Observation;
import com.example.jiwalltest.observation.entities.ObservationStatus;
import com.example.jiwalltest.observation.entities.Proposal;
import com.example.jiwalltest.observation.repositories.ObservationRepository;
import com.example.jiwalltest.observation.repositories.ProposalRepository;
import com.example.jiwalltest.problem.dtos.ProblemProcessingCommand;
import com.example.jiwalltest.problem.dtos.ProblemProcessingResult;
import com.example.jiwalltest.problem.services.ProblemService;
import com.example.jiwalltest.shared.errors.ResourceNotFoundException;
import com.example.jiwalltest.shared.text.TextMatcher;
import java.time.Instant;
import java.util.Optional;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Slf4j
public class ObservationPersistenceService {

    private final ObservationRepository observationRepository;
    private final ProposalRepository proposalRepository;
    private final ProblemService problemService;

    @Transactional
    public Observation createReceived(
            String rawText,
            Long authorId,
            Instant observedAt,
            String deduplicationKey
    ) {
        Observation observation = new Observation();
        observation.setRawText(rawText);
        observation.setAuthorId(authorId);
        observation.setObservedAt(observedAt);
        observation.setReceivedAt(Instant.now());
        observation.setProcessingStatus(ObservationStatus.RECEIVED);
        observation.setDeduplicationKey(deduplicationKey);
        Observation saved = observationRepository.save(observation);
        log.info("Observation {} enregistrée en RECEIVED pour l'utilisateur {}", saved.getId(), authorId);
        return saved;
    }

    @Transactional(readOnly = true)
    public Optional<ProcessedObservation> findByDeduplicationKey(String deduplicationKey) {
        return observationRepository.findByDeduplicationKey(deduplicationKey)
                .map(observation -> new ProcessedObservation(
                        observation,
                        proposalRepository.findByObservationId(observation.getId()).orElse(null)
                ));
    }

    @Transactional
    public Observation markAiFailed(Long observationId) {
        Observation observation = findObservation(observationId);
        observation.setProcessingStatus(ObservationStatus.AI_FAILED);
        Observation saved = observationRepository.save(observation);
        log.info("Observation {} marquée AI_FAILED", saved.getId());
        return saved;
    }

    @Transactional
    public ProcessedObservation processAnalysis(
            Long observationId,
            ObservationAnalysis analysis,
            JiwallUserDetails author
    ) {
        Observation observation = findObservation(observationId);
        Instant now = Instant.now();
        String sanitizedLotCode = sanitizeLotCode(observation.getRawText(), analysis.lotCode());
        String sanitizedProjectCode = sanitizeProjectCode(analysis.projectCode(), sanitizedLotCode);
        String sanitizedRoom = sanitizeRoom(analysis.room(), sanitizedLotCode, sanitizedProjectCode);

        Proposal proposal = new Proposal();
        proposal.setObservationId(observation.getId());
        proposal.setProvider(analysis.provider());
        proposal.setModel(analysis.model());
        proposal.setProjectCode(sanitizedProjectCode);
        proposal.setLotCode(sanitizedLotCode);
        proposal.setRoom(sanitizedRoom);
        proposal.setProblemNature(analysis.problemNature());
        proposal.setDescribedAction(analysis.describedAction());
        proposal.setProposedActionType(analysis.proposedActionType());
        proposal.setRawResponse(analysis.rawResponse());
        proposal.setCreatedAt(now);
        Proposal savedProposal = proposalRepository.save(proposal);
        log.debug(
                "Proposition {} enregistrée pour l'observation {} (fournisseur={}, modèle={})",
                savedProposal.getId(),
                observation.getId(),
                analysis.provider(),
                analysis.model()
        );

        ProblemProcessingCommand command = new ProblemProcessingCommand(
                observation.getId(),
                author.getUserId(),
                author.getFullName(),
                author.getRole(),
                author.getOrganizationId(),
                observation.getRawText(),
                observation.getObservedAt(),
                sanitizedProjectCode,
                sanitizedLotCode,
                sanitizedRoom,
                analysis.problemNature(),
                analysis.proposedActionType(),
                analysis.describedAction()
        );
        ProblemProcessingResult result = problemService.processObservation(command);

        observation.setProblemId(result.problemId());
        observation.setClarificationQuestion(result.clarificationQuestion());
        observation.setPossiblyRelatedProblemId(result.possiblyRelatedProblemId());
        observation.setProcessingStatus(
                result.needsClarification()
                        ? ObservationStatus.NEEDS_CLARIFICATION
                        : ObservationStatus.ATTACHED
        );
        Observation savedObservation = observationRepository.save(observation);
        log.debug(
                "Traitement de l'observation {} terminé : problème={}, clarification={}",
                savedObservation.getId(),
                result.problemId(),
                result.needsClarification()
        );

        return new ProcessedObservation(savedObservation, savedProposal);
    }

    private Observation findObservation(Long observationId) {
        return observationRepository.findById(observationId)
                .orElseThrow(() -> new ResourceNotFoundException("Observation introuvable."));
    }

    private String sanitizeLotCode(String rawText, String lotCode) {
        return lotCode != null && TextMatcher.containsToken(rawText, lotCode) ? lotCode : null;
    }

    private String sanitizeProjectCode(String projectCode, String sanitizedLotCode) {
        if (projectCode == null) {
            return null;
        }
        String normalizedProjectCode = TextMatcher.normalize(projectCode);
        if (normalizedProjectCode.matches("^[A-Z]{1,3}\\d{2,5}$")) {
            return null;
        }
        if (sanitizedLotCode != null && normalizedProjectCode.equals(TextMatcher.normalize(sanitizedLotCode))) {
            return null;
        }
        return projectCode;
    }

    private String sanitizeRoom(String room, String sanitizedLotCode, String sanitizedProjectCode) {
        if (room == null) {
            return null;
        }
        String normalizedRoom = TextMatcher.normalize(room);
        if (normalizedRoom.matches("^[A-Z]{1,3}\\d{2,5}$")) {
            return null;
        }
        if (sanitizedLotCode != null && normalizedRoom.equals(TextMatcher.normalize(sanitizedLotCode))) {
            return null;
        }
        return sanitizedProjectCode != null
                && normalizedRoom.equals(TextMatcher.normalize(sanitizedProjectCode))
                ? null
                : room;
    }

    public record ProcessedObservation(Observation observation, Proposal proposal) {
    }
}
