package com.example.jiwalltest.identity.dtos;

import com.example.jiwalltest.identity.entities.UserRole;
import java.util.Set;

public record CurrentUserDto(
        Long id,
        String phone,
        String fullName,
        UserRole role,
        Long organizationId,
        Set<Long> projectIds
) {
}
