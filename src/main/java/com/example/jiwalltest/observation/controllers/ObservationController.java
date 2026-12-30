package com.example.jiwalltest.observation.controllers;

import com.example.jiwalltest.observation.dtos.CreateObservationRequest;
import com.example.jiwalltest.observation.dtos.ObservationResponse;
import com.example.jiwalltest.observation.services.ObservationService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/observations")
@RequiredArgsConstructor
@Tag(name = "Observations", description = "Saisie et structuration des observations de chantier")
@SecurityRequirement(name = "bearerAuth")
public class ObservationController {

    private final ObservationService observationService;

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(
            summary = "Créer une observation",
            description = "Enregistre le texte brut, le fait structurer par l'IA, conserve la proposition "
                    + "IA et rattache l'observation à un problème existant ou nouveau."
    )
    public ObservationResponse create(@Valid @RequestBody CreateObservationRequest request) {
        return observationService.create(request);
    }
}
