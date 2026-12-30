package com.example.jiwalltest.identity.dtos;

import jakarta.validation.constraints.NotBlank;

public record LoginRequest(
        @NotBlank(message = "Le numéro de téléphone est obligatoire.")
        String phone,

        @NotBlank(message = "Le mot de passe est obligatoire.")
        String password
) {
}
