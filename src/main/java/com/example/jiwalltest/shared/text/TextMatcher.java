package com.example.jiwalltest.shared.text;

import java.text.Normalizer;
import java.util.Locale;
import java.util.regex.Pattern;

public final class TextMatcher {

    private TextMatcher() {
    }

    public static String normalize(String value) {
        return Normalizer.normalize(value, Normalizer.Form.NFD)
                .replaceAll("\\p{M}", "")
                .toUpperCase(Locale.ROOT);
    }

    public static String normalizeLower(String value) {
        return normalize(value).toLowerCase(Locale.ROOT);
    }

    public static boolean containsToken(String rawText, String token) {
        if (rawText == null || token == null || token.isBlank()) {
            return false;
        }
        String normalizedText = normalize(rawText);
        String normalizedToken = normalize(token);
        Pattern pattern = Pattern.compile(
                "(?<![A-Z0-9])" + Pattern.quote(normalizedToken) + "(?![A-Z0-9])"
        );
        return pattern.matcher(normalizedText).find();
    }
}
