package com.example.jiwalltest.problem.services;

import com.example.jiwalltest.identity.security.JiwallUserDetails;
import com.example.jiwalltest.problem.entities.Problem;
import com.example.jiwalltest.problem.repositories.ProblemRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Slf4j
public class ProblemAccessService {

    private final ProblemRepository problemRepository;

    @Transactional(readOnly = true)
    public boolean canRead(JiwallUserDetails user, Long problemId) {
        if (problemId == null) {
            return false;
        }
        return problemRepository.findById(problemId)
                .map(problem -> canRead(user, problem))
                .orElse(false);
    }

    public boolean canRead(JiwallUserDetails user, Problem problem) {
        if (problem == null) {
            return false;
        }
        boolean allowed = switch (user.getRole()) {
            case ADMIN -> true;
            case INTERNAL_ENGINEER -> user.getProjectIds().contains(problem.getProjectId());
            case EXTERNAL_PROVIDER -> user.getProjectIds().contains(problem.getProjectId())
                    && problem.getConcernedOrganizationIds().contains(user.getOrganizationId());
        };
        if (!allowed) {
            log.debug(
                    "Lecture refusée du problème {} pour l'utilisateur {}",
                    problem.getId(),
                    user.getUserId()
            );
        }
        return allowed;
    }
}
