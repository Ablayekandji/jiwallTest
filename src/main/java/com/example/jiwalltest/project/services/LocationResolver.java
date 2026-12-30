package com.example.jiwalltest.project.services;

import com.example.jiwalltest.project.dtos.ResolvedLocation;
import com.example.jiwalltest.project.entities.Lot;
import com.example.jiwalltest.project.entities.Project;
import java.util.Optional;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Slf4j
public class LocationResolver {

    private final ProjectService projectService;

    @Transactional(readOnly = true)
    public Optional<ResolvedLocation> resolve(String rawText) {
        Optional<Lot> mentionedLot = projectService.findLotMentionedInText(rawText);
        Optional<Project> mentionedProject = projectService.findProjectMentionedInText(rawText);

        Optional<ResolvedLocation> resolved;
        if (mentionedLot.isPresent()) {
            Lot lot = mentionedLot.get();
            if (mentionedProject.isPresent() && !mentionedProject.get().getId().equals(lot.getProjectId())) {
                resolved = Optional.of(new ResolvedLocation(mentionedProject.get().getId(), null));
            } else {
                resolved = Optional.of(new ResolvedLocation(lot.getProjectId(), lot.getId()));
            }
        } else {
            resolved = mentionedProject.map(project -> new ResolvedLocation(project.getId(), null));
        }

        if (resolved.isPresent()) {
            ResolvedLocation location = resolved.get();
            log.debug(
                    "Localisation résolue depuis le texte : projet={}, lot={}",
                    location.projectId(),
                    location.lotId()
            );
        } else {
            log.debug("Aucune localisation projet/lot trouvée dans le texte.");
        }
        return resolved;
    }
}
