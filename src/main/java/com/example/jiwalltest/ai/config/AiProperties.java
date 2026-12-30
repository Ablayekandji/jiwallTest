package com.example.jiwalltest.ai.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "jiwall.ai")
public record AiProperties(String provider, DeepSeek deepseek, Ollama ollama) {

    public AiProperties {
        if (provider == null || !isSupported(provider)) {
            throw new IllegalArgumentException(
                    "Fournisseur IA invalide : valeurs acceptées simulated, deepseek, ollama."
            );
        }
        if ("deepseek".equals(provider) && (deepseek == null
                || isBlank(deepseek.apiKey())
                || isBlank(deepseek.baseUrl())
                || isBlank(deepseek.model()))) {
            throw new IllegalArgumentException(
                    "La configuration DeepSeek (clé API, URL et modèle) est obligatoire."
            );
        }
        if ("ollama".equals(provider) && (ollama == null
                || isBlank(ollama.baseUrl())
                || isBlank(ollama.model()))) {
            throw new IllegalArgumentException(
                    "La configuration Ollama (URL et modèle) est obligatoire."
            );
        }
    }

    private static boolean isSupported(String value) {
        return "simulated".equals(value) || "deepseek".equals(value) || "ollama".equals(value);
    }

    private static boolean isBlank(String value) {
        return value == null || value.isBlank();
    }

    public record DeepSeek(String apiKey, String baseUrl, String model) {
    }

    public record Ollama(String baseUrl, String model) {
    }
}
