package com.example.jiwalltest.problem;

import com.example.jiwalltest.identity.entities.UserRole;
import com.example.jiwalltest.identity.security.JiwallUserDetails;
import com.example.jiwalltest.problem.entities.Problem;
import com.example.jiwalltest.problem.repositories.ProblemRepository;
import com.example.jiwalltest.problem.services.ProblemAccessService;
import java.util.Optional;
import java.util.Set;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class ProblemAccessServiceTest {

    private ProblemAccessService service;

    @BeforeEach
    void setUp() {
        ProblemRepository problemRepository = mock(ProblemRepository.class);
        Problem problem = new Problem();
        problem.setId(5L);
        problem.setProjectId(1L);
        problem.setConcernedOrganizationIds(Set.of(10L));
        when(problemRepository.findById(5L)).thenReturn(Optional.of(problem));

        service = new ProblemAccessService(problemRepository);
    }

    @Test
    void unExterneNeVoitQueLesProblemesDeSonProjetQuiConcernentSonOrganisation() {
        assertTrue(service.canRead(user(UserRole.EXTERNAL_PROVIDER, 10L, Set.of(1L)), 5L));
        assertFalse(service.canRead(user(UserRole.EXTERNAL_PROVIDER, 11L, Set.of(1L)), 5L));
        assertFalse(service.canRead(user(UserRole.EXTERNAL_PROVIDER, 10L, Set.of(2L)), 5L));
    }

    @Test
    void unInterneVoitLesProblemesDesProjetsAuxquelsIlEstAffecte() {
        assertTrue(service.canRead(user(UserRole.INTERNAL_ENGINEER, 1L, Set.of(1L)), 5L));
        assertFalse(service.canRead(user(UserRole.INTERNAL_ENGINEER, 1L, Set.of(2L)), 5L));
        assertTrue(service.canRead(user(UserRole.ADMIN, 1L, Set.of()), 5L));
    }

    private JiwallUserDetails user(UserRole role, Long organizationId, Set<Long> projectIds) {
        return new JiwallUserDetails(
                1L,
                "221770000001",
                "Test",
                "hash",
                role,
                organizationId,
                projectIds,
                true
        );
    }
}
