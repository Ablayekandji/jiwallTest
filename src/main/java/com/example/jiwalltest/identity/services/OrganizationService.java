package com.example.jiwalltest.identity.services;

import com.example.jiwalltest.identity.dtos.OrganizationSummary;
import com.example.jiwalltest.identity.entities.OrganizationType;
import com.example.jiwalltest.identity.entities.Trade;
import com.example.jiwalltest.identity.repositories.OrganizationRepository;
import java.util.Collection;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class OrganizationService {

    private final OrganizationRepository organizationRepository;

    @Transactional(readOnly = true)
    public List<OrganizationSummary> findExternalByTradeAndIds(Collection<Long> ids, Trade trade) {
        if (ids == null || ids.isEmpty()) {
            return List.of();
        }
        return organizationRepository.findByIdInAndTypeAndTrade(ids, OrganizationType.EXTERNAL, trade).stream()
                .map(organization -> new OrganizationSummary(organization.getId(), organization.getName()))
                .toList();
    }

    @Transactional(readOnly = true)
    public List<OrganizationSummary> findSummariesByIds(Collection<Long> ids) {
        if (ids == null || ids.isEmpty()) {
            return List.of();
        }
        return organizationRepository.findAllById(ids).stream()
                .map(organization -> new OrganizationSummary(organization.getId(), organization.getName()))
                .toList();
    }
}
