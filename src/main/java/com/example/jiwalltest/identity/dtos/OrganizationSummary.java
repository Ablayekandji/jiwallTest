package com.example.jiwalltest.identity.dtos;

import com.example.jiwalltest.identity.entities.OrganizationType;

public record OrganizationSummary(Long id, String name, OrganizationType type) {
}
