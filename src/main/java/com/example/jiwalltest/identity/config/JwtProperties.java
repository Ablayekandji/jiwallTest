package com.example.jiwalltest.identity.config;

import java.nio.charset.StandardCharsets;
import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "jiwall.security.jwt")
public record JwtProperties(String secret, long expirationMinutes, String issuer) {

    public JwtProperties {
        if (secret == null || secret.getBytes(StandardCharsets.UTF_8).length < 32) {
            throw new IllegalArgumentException("Le secret JWT doit contenir au moins 32 octets.");
        }
        if (expirationMinutes <= 0) {
            throw new IllegalArgumentException("La durée d'expiration du jeton JWT doit être positive.");
        }
        if (issuer == null || issuer.isBlank()) {
            throw new IllegalArgumentException("L'émetteur du jeton JWT est obligatoire.");
        }
    }
}
