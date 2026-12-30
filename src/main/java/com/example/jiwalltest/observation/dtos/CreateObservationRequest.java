package com.example.jiwalltest.observation.dtos;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import java.time.Instant;

public record CreateObservationRequest(
        @NotBlank(message = "Le texte de l'observation est obligatoire.")
        String text,

        @NotNull(message = "La date de l'observation est obligatoire.")
        Instant observedAt
) {
}
