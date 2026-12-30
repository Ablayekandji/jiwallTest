package com.example.jiwalltest.identity.services;

import com.example.jiwalltest.identity.config.JwtProperties;
import com.example.jiwalltest.identity.security.JiwallUserDetails;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Date;
import javax.crypto.SecretKey;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

@Service
@Slf4j
public class JwtService {

    private final SecretKey signingKey;
    private final long expirationMinutes;
    private final String issuer;

    public JwtService(JwtProperties properties) {
        this.signingKey = Keys.hmacShaKeyFor(properties.secret().getBytes(StandardCharsets.UTF_8));
        this.expirationMinutes = properties.expirationMinutes();
        this.issuer = properties.issuer();
    }

    public GeneratedToken generateToken(JiwallUserDetails user) {
        Instant issuedAt = Instant.now();
        Instant expiresAt = issuedAt.plus(expirationMinutes, ChronoUnit.MINUTES);

        String token = Jwts.builder()
                .subject(String.valueOf(user.getUserId()))
                .issuer(issuer)
                .issuedAt(Date.from(issuedAt))
                .expiration(Date.from(expiresAt))
                .claim("phone", user.getPhone())
                .claim("role", user.getRole().name())
                .signWith(signingKey, Jwts.SIG.HS256)
                .compact();

        log.debug("Jeton JWT généré pour l'utilisateur {} (expiration : {})", user.getUserId(), expiresAt);
        return new GeneratedToken(token, expiresAt);
    }

    public Long extractUserId(String token) {
        Claims claims = Jwts.parser()
                .verifyWith(signingKey)
                .requireIssuer(issuer)
                .build()
                .parseSignedClaims(token)
                .getPayload();
        return Long.valueOf(claims.getSubject());
    }

    public record GeneratedToken(String token, Instant expiresAt) {
    }
}
