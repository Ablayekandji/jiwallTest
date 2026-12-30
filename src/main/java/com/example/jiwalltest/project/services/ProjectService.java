package com.example.jiwalltest.project.services;

import com.example.jiwalltest.identity.dtos.OrganizationSummary;
import com.example.jiwalltest.identity.entities.Trade;
import com.example.jiwalltest.identity.services.OrganizationService;
import com.example.jiwalltest.project.entities.Lot;
import com.example.jiwalltest.project.dtos.LotSummary;
import com.example.jiwalltest.project.dtos.ProjectSummary;
import com.example.jiwalltest.project.entities.Project;
import com.example.jiwalltest.project.entities.ProjectOrganization;
import com.example.jiwalltest.project.repositories.LotRepository;
import com.example.jiwalltest.project.repositories.ProjectOrganizationRepository;
import com.example.jiwalltest.project.repositories.ProjectRepository;
import com.example.jiwalltest.shared.text.TextMatcher;
import java.util.Collection;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class ProjectService {

    private final ProjectRepository projectRepository;
    private final LotRepository lotRepository;
    private final ProjectOrganizationRepository projectOrganizationRepository;
    private final OrganizationService organizationService;

    @Transactional(readOnly = true)
    public Optional<Project> findProjectByCode(String code) {
        return projectRepository.findByCode(normalizeCode(code));
    }

    @Transactional(readOnly = true)
    public List<Lot> findLotsByCode(String code) {
        return lotRepository.findByCode(normalizeCode(code));
    }

    @Transactional(readOnly = true)
    public Optional<Lot> findLotMentionedInText(String rawText) {
        List<Lot> matches = lotRepository.findAll().stream()
                .filter(lot -> TextMatcher.containsToken(rawText, lot.getCode()))
                .toList();
        return matches.size() == 1 ? Optional.of(matches.getFirst()) : Optional.empty();
    }

    @Transactional(readOnly = true)
    public Optional<Project> findProjectMentionedInText(String rawText) {
        List<Project> matches = projectRepository.findAll().stream()
                .filter(project -> TextMatcher.containsToken(rawText, project.getCode())
                        || TextMatcher.containsToken(rawText, project.getName()))
                .toList();
        return matches.size() == 1 ? Optional.of(matches.getFirst()) : Optional.empty();
    }

    @Transactional(readOnly = true)
    public List<ProjectSummary> findProjectSummariesByIds(Collection<Long> ids) {
        if (ids == null || ids.isEmpty()) {
            return List.of();
        }
        return projectRepository.findAllById(ids).stream()
                .map(project -> new ProjectSummary(project.getId(), project.getCode(), project.getName()))
                .toList();
    }

    @Transactional(readOnly = true)
    public List<LotSummary> findLotSummariesByIds(Collection<Long> ids) {
        if (ids == null || ids.isEmpty()) {
            return List.of();
        }
        return lotRepository.findAllById(ids).stream()
                .map(lot -> new LotSummary(lot.getId(), lot.getCode()))
                .toList();
    }

    @Transactional(readOnly = true)
    public boolean organizationOperatesOnProject(Long projectId, Long organizationId) {
        return projectOrganizationRepository.existsByProjectIdAndOrganizationId(projectId, organizationId);
    }

    @Transactional(readOnly = true)
    public List<OrganizationSummary> findExternalOrganizationsByTrade(Long projectId, Trade trade) {
        List<Long> organizationIds = projectOrganizationRepository.findByProjectId(projectId).stream()
                .map(ProjectOrganization::getOrganizationId)
                .toList();
        return organizationService.findExternalByTradeAndIds(organizationIds, trade);
    }

    private String normalizeCode(String code) {
        return code.trim().toUpperCase(Locale.ROOT);
    }
}
