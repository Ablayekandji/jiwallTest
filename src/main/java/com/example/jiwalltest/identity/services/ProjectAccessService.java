package com.example.jiwalltest.identity.services;

import com.example.jiwalltest.identity.entities.UserRole;
import com.example.jiwalltest.identity.security.JiwallUserDetails;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

@Service
@Slf4j
public class ProjectAccessService {

    public boolean canAccess(JiwallUserDetails user, Long projectId) {
        boolean allowed = user.getRole() == UserRole.ADMIN
                || (projectId != null && user.getProjectIds().contains(projectId));
        if (!allowed) {
            log.debug(
                    "Accès refusé à l'utilisateur {} (rôle={}) pour le projet {}",
                    user.getUserId(),
                    user.getRole(),
                    projectId
            );
        }
        return allowed;
    }
}
