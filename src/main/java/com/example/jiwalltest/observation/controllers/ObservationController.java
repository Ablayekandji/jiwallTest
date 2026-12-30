package com.example.jiwalltest.observation.controllers;

import com.example.jiwalltest.observation.dtos.CreateObservationRequest;
import com.example.jiwalltest.observation.dtos.ObservationCreationResult;
import com.example.jiwalltest.observation.dtos.ObservationResponse;
import com.example.jiwalltest.observation.services.ObservationService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/observations")
@RequiredArgsConstructor
@Tag(name = "Observations", description = "Saisie et structuration des observations de chantier")
@SecurityRequirement(name = "bearerAuth")
public class ObservationController {

    private final ObservationService observationService;

    @PostMapping
    @Operation(
            summary = "Créer une observation",
            description = "Enregistre le texte brut, le fait structurer par l'IA, conserve la proposition "
                    + "IA et rattache l'observation à un problème existant ou nouveau. "
                    + "Retourne 201 pour une nouvelle observation et 200 avec l'observation existante "
                    + "pour un doublon (même auteur, même jour, même texte)."
    )
    public ResponseEntity<ObservationResponse> create(@Valid @RequestBody CreateObservationRequest request) {
        ObservationCreationResult result = observationService.create(request);
        HttpStatus status = result.created() ? HttpStatus.CREATED : HttpStatus.OK;
        return ResponseEntity.status(status).body(result.response());
    }
}
