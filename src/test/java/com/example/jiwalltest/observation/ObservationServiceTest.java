package com.example.jiwalltest.observation;

import com.example.jiwalltest.ai.services.AiAnalysisException;
import com.example.jiwalltest.ai.services.ObservationAnalyzer;
import com.example.jiwalltest.identity.entities.UserRole;
import com.example.jiwalltest.identity.security.JiwallUserDetails;
import com.example.jiwalltest.identity.services.CurrentUserService;
import com.example.jiwalltest.identity.services.ProjectAccessService;
import com.example.jiwalltest.observation.dtos.CreateObservationRequest;
import com.example.jiwalltest.observation.dtos.ObservationResponse;
import com.example.jiwalltest.observation.entities.Observation;
import com.example.jiwalltest.observation.entities.ObservationStatus;
import com.example.jiwalltest.observation.services.ObservationMapper;
import com.example.jiwalltest.observation.services.ObservationPersistenceService;
import com.example.jiwalltest.observation.services.ObservationService;
import com.example.jiwalltest.problem.services.ProblemAccessService;
import com.example.jiwalltest.project.dtos.ResolvedLocation;
import com.example.jiwalltest.project.services.LocationResolver;
import java.time.Instant;
import java.util.Optional;
import java.util.Set;
import org.junit.jupiter.api.Test;
import org.springframework.security.access.AccessDeniedException;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class ObservationServiceTest {

    private static final Instant OBSERVED_AT = Instant.parse("2026-12-21T09:00:00Z");

    @Test
    void marqueLObservationAiFailedQuandLeFournisseurIAEchoue() {
        ObservationPersistenceService persistenceService = mock(ObservationPersistenceService.class);
        ObservationAnalyzer analyzer = mock(ObservationAnalyzer.class);
        CurrentUserService currentUserService = mock(CurrentUserService.class);
        LocationResolver locationResolver = mock(LocationResolver.class);
        ProjectAccessService projectAccessService = mock(ProjectAccessService.class);
        ProblemAccessService problemAccessService = mock(ProblemAccessService.class);
        ObservationService service = new ObservationService(
                persistenceService,
                analyzer,
                currentUserService,
                locationResolver,
                projectAccessService,
                problemAccessService,
                new ObservationMapper()
        );

        Instant receivedAt = Instant.parse("2026-12-21T09:00:05Z");
        JiwallUserDetails author = user(UserRole.INTERNAL_ENGINEER, Set.of(1L));
        Observation received = observation(10L, "Infiltration à l'A302.", ObservationStatus.RECEIVED, receivedAt);
        Observation failed = observation(10L, "Infiltration à l'A302.", ObservationStatus.AI_FAILED, receivedAt);

        when(currentUserService.getCurrentUser()).thenReturn(author);
        when(locationResolver.resolve("Infiltration à l'A302."))
                .thenReturn(Optional.of(new ResolvedLocation(1L, 1L)));
        when(projectAccessService.canAccess(author, 1L)).thenReturn(true);
        when(persistenceService.createReceived("Infiltration à l'A302.", 1L, OBSERVED_AT)).thenReturn(received);
        when(analyzer.analyze("Infiltration à l'A302.")).thenThrow(new AiAnalysisException("Fournisseur indisponible."));
        when(persistenceService.markAiFailed(10L)).thenReturn(failed);

        ObservationResponse response = service.create(new CreateObservationRequest("Infiltration à l'A302.", OBSERVED_AT));

        assertEquals(ObservationStatus.AI_FAILED, response.status());
        assertEquals("Infiltration à l'A302.", response.rawText());
        assertNull(response.problemId());
        assertNull(response.proposal());
        verify(persistenceService, never()).processAnalysis(anyLong(), any(), any());
    }

    @Test
    void refuseAvantSauvegardeEtSansAppelIAQuandLeProjetNestPasAutorise() {
        ObservationPersistenceService persistenceService = mock(ObservationPersistenceService.class);
        ObservationAnalyzer analyzer = mock(ObservationAnalyzer.class);
        CurrentUserService currentUserService = mock(CurrentUserService.class);
        LocationResolver locationResolver = mock(LocationResolver.class);
        ProjectAccessService projectAccessService = mock(ProjectAccessService.class);
        ProblemAccessService problemAccessService = mock(ProblemAccessService.class);
        ObservationService service = new ObservationService(
                persistenceService,
                analyzer,
                currentUserService,
                locationResolver,
                projectAccessService,
                problemAccessService,
                new ObservationMapper()
        );

        JiwallUserDetails externalAuthor = user(UserRole.EXTERNAL_PROVIDER, Set.of(2L));
        when(currentUserService.getCurrentUser()).thenReturn(externalAuthor);
        when(locationResolver.resolve("Infiltration à l'A302."))
                .thenReturn(Optional.of(new ResolvedLocation(1L, 1L)));
        when(projectAccessService.canAccess(externalAuthor, 1L)).thenReturn(false);

        assertThrows(
                AccessDeniedException.class,
                () -> service.create(new CreateObservationRequest("Infiltration à l'A302.", OBSERVED_AT))
        );

        verify(persistenceService, never()).createReceived(any(), any(), any());
        verify(analyzer, never()).analyze(any());
    }

    private JiwallUserDetails user(UserRole role, Set<Long> projectIds) {
        return new JiwallUserDetails(
                1L,
                "221770000001",
                "Test",
                "hash",
                role,
                1L,
                projectIds,
                true
        );
    }

    private Observation observation(Long id, String rawText, ObservationStatus status, Instant receivedAt) {
        Observation observation = new Observation();
        observation.setId(id);
        observation.setRawText(rawText);
        observation.setAuthorId(1L);
        observation.setObservedAt(OBSERVED_AT);
        observation.setReceivedAt(receivedAt);
        observation.setProcessingStatus(status);
        return observation;
    }
}
