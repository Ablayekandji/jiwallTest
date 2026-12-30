package com.example.jiwalltest.identity.controllers;

import com.example.jiwalltest.identity.dtos.CurrentUserDto;
import com.example.jiwalltest.identity.dtos.LoginRequest;
import com.example.jiwalltest.identity.dtos.LoginResponse;
import com.example.jiwalltest.identity.services.AuthService;
import com.example.jiwalltest.identity.services.CurrentUserService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/auth")
@RequiredArgsConstructor
@Tag(name = "Authentification", description = "Connexion et profil de l'utilisateur courant")
public class AuthController {

    private final AuthService authService;
    private final CurrentUserService currentUserService;

    @PostMapping("/login")
    @Operation(
            summary = "Connexion par téléphone",
            description = "Authentifie l'utilisateur et retourne un jeton JWT à utiliser dans "
                    + "l'en-tête Authorization: Bearer <token>."
    )
    public LoginResponse login(@Valid @RequestBody LoginRequest request) {
        return authService.login(request);
    }

    @GetMapping("/me")
    @Operation(summary = "Profil de l'utilisateur connecté")
    @SecurityRequirement(name = "bearerAuth")
    public CurrentUserDto me() {
        return currentUserService.getCurrentUserDto();
    }
}
