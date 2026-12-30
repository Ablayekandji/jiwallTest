package com.example.jiwalltest.identity.services;

import com.example.jiwalltest.identity.dtos.CurrentUserDto;
import com.example.jiwalltest.identity.security.JiwallUserDetails;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;

@Service
public class CurrentUserService {

    public JiwallUserDetails getCurrentUser() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null || !(authentication.getPrincipal() instanceof JiwallUserDetails user)) {
            throw new IllegalStateException("Aucun utilisateur authentifié.");
        }
        return user;
    }

    public CurrentUserDto getCurrentUserDto() {
        return toDto(getCurrentUser());
    }

    public CurrentUserDto toDto(JiwallUserDetails user) {
        return new CurrentUserDto(
                user.getUserId(),
                user.getPhone(),
                user.getFullName(),
                user.getRole(),
                user.getOrganizationId(),
                user.getProjectIds()
        );
    }
}
