package com.example.jiwalltest.observation.services;

import com.example.jiwalltest.shared.text.TextMatcher;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.HexFormat;

public final class ObservationDeduplicationKey {

    private ObservationDeduplicationKey() {
    }

    public static String generate(Long authorId, Instant observedAt, String rawText) {
        String normalizedText = TextMatcher.normalizeLower(rawText)
                .replaceAll("\\s+", " ")
                .trim();
        String date = observedAt.atZone(ZoneOffset.UTC).toLocalDate().toString();
        String input = authorId + "|" + date + "|" + normalizedText;
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] hash = digest.digest(input.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(hash);
        } catch (NoSuchAlgorithmException exception) {
            throw new IllegalStateException("Algorithme SHA-256 indisponible.", exception);
        }
    }
}
