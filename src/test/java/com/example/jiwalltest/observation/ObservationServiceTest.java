package com.example.jiwalltest.observation;

import com.example.jiwalltest.ai.services.AiAnalysisException;
import com.example.jiwalltest.ai.services.ObservationAnalyzer;
import com.example.jiwalltest.identity.entities.UserRole;
import com.example.jiwalltest.identity.security.JiwallUserDetails;
import com.example.jiwalltest.identity.services.CurrentUserService;
import com.example.jiwalltest.identity.services.ProjectAccessService;
import com.example.jiwalltest.observation.dtos.CreateObservationRequest;
import com.example.jiwalltest.observation.dtos.ObservationCreationResult;
import com.example.jiwalltest.observation.dtos.ObservationResponse;
import com.example.jiwalltest.observation.entities.Observation;
import com.example.jiwalltest.observation.entities.ObservationStatus;
import com.example.jiwalltest.observation.services.ObservationDeduplicationKey;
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
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class ObservationServiceTest {

    private static final Instant OBSERVED_AT = Instant.parse("2026-12-21T09:00:00Z");
    private static final String RAW_TEXT = "Infiltration à l'A302.";

    @Test
    void marqueLObservationAiFailedQuandLeFournisseurIAEchoue() {
        Fixture fixture = new Fixture();
        Instant receivedAt = Instant.parse("2026-12-21T09:00:05Z");
        JiwallUserDetails author = user(UserRole.INTERNAL_ENGINEER, Set.of(1L));
        String dedupKey = ObservationDeduplicationKey.generate(1L, OBSERVED_AT, RAW_TEXT);
        Observation received = observation(10L, RAW_TEXT, ObservationStatus.RECEIVED, receivedAt);
        Observation failed = observation(10L, RAW_TEXT, ObservationStatus.AI_FAILED, receivedAt);

        when(fixture.currentUserService.getCurrentUser()).thenReturn(author);
        when(fixture.locationResolver.resolve(RAW_TEXT)).thenReturn(Optional.of(new ResolvedLocation(1L, 1L)));
        when(fixture.projectAccessService.canAccess(author, 1L)).thenReturn(true);
        when(fixture.persistenceService.findByDeduplicationKey(dedupKey)).thenReturn(Optional.empty());
        when(fixture.persistenceService.createReceived(RAW_TEXT, 1L, OBSERVED_AT, dedupKey)).thenReturn(received);
        when(fixture.analyzer.analyze(RAW_TEXT)).thenThrow(new AiAnalysisException("Fournisseur indisponible."));
        when(fixture.persistenceService.markAiFailed(10L)).thenReturn(failed);

        ObservationCreationResult result = fixture.service.create(new CreateObservationRequest(RAW_TEXT, OBSERVED_AT));

        ObservationResponse response = result.response();
        assertEquals(true, result.created());
        assertEquals(ObservationStatus.AI_FAILED, response.status());
        assertEquals(RAW_TEXT, response.rawText());
        assertNull(response.problemId());
        assertNull(response.proposal());
        verify(fixture.persistenceService, never()).processAnalysis(anyLong(), any(), any());
    }

    @Test
    void refuseAvantSauvegardeEtSansAppelIAQuandLeProjetNestPasAutorise() {
        Fixture fixture = new Fixture();
        JiwallUserDetails externalAuthor = user(UserRole.EXTERNAL_PROVIDER, Set.of(2L));
        when(fixture.currentUserService.getCurrentUser()).thenReturn(externalAuthor);
        when(fixture.locationResolver.resolve(RAW_TEXT)).thenReturn(Optional.of(new ResolvedLocation(1L, 1L)));
        when(fixture.projectAccessService.canAccess(externalAuthor, 1L)).thenReturn(false);

        assertThrows(
                AccessDeniedException.class,
                () -> fixture.service.create(new CreateObservationRequest(RAW_TEXT, OBSERVED_AT))
        );

        verify(fixture.persistenceService, never()).findByDeduplicationKey(anyString());
        verify(fixture.persistenceService, never()).createReceived(anyString(), anyLong(), any(), anyString());
        verify(fixture.analyzer, never()).analyze(any());
    }

    @Test
    void retourneLObservationExistanteSansAppelIAQuandLeDoublonEstDetecte() {
        Fixture fixture = new Fixture();
        JiwallUserDetails author = user(UserRole.INTERNAL_ENGINEER, Set.of(1L));
        String dedupKey = ObservationDeduplicationKey.generate(1L, OBSERVED_AT, RAW_TEXT);
        Observation existing = observation(15L, RAW_TEXT, ObservationStatus.ATTACHED, OBSERVED_AT);
        existing.setProblemId(4L);
        ObservationPersistenceService.ProcessedObservation processed =
                new ObservationPersistenceService.ProcessedObservation(existing, null);

        when(fixture.currentUserService.getCurrentUser()).thenReturn(author);
        when(fixture.locationResolver.resolve(RAW_TEXT)).thenReturn(Optional.of(new ResolvedLocation(1L, 1L)));
        when(fixture.projectAccessService.canAccess(author, 1L)).thenReturn(true);
        when(fixture.persistenceService.findByDeduplicationKey(dedupKey)).thenReturn(Optional.of(processed));

        ObservationCreationResult result = fixture.service.create(new CreateObservationRequest(RAW_TEXT, OBSERVED_AT));

        assertEquals(false, result.created());
        assertEquals(15L, result.response().id());
        assertEquals(4L, result.response().problemId());
        verify(fixture.persistenceService, never()).createReceived(anyString(), anyLong(), any(), anyString());
        verify(fixture.analyzer, never()).analyze(any());
    }

    private class Fixture {
        final ObservationPersistenceService persistenceService = mock(ObservationPersistenceService.class);
        final ObservationAnalyzer analyzer = mock(ObservationAnalyzer.class);
        final CurrentUserService currentUserService = mock(CurrentUserService.class);
        final LocationResolver locationResolver = mock(LocationResolver.class);
        final ProjectAccessService projectAccessService = mock(ProjectAccessService.class);
        final ProblemAccessService problemAccessService = mock(ProblemAccessService.class);
        final ObservationService service = new ObservationService(
                persistenceService,
                analyzer,
                currentUserService,
                locationResolver,
                projectAccessService,
                problemAccessService,
                new ObservationMapper()
        );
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
