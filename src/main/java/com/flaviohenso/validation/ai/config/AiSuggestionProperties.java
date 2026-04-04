package com.flaviohenso.validation.ai.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * Liga/desliga o endpoint de sugestão ({@code validation.ai.enabled}). A API key do Gemini (Google
 * GenAI) vem de {@code spring.ai.google.genai.api-key} (Spring AI), tipicamente via {@code GEMINI_API_KEY}.
 */
@ConfigurationProperties(prefix = "validation.ai")
public record AiSuggestionProperties(boolean enabled, String modelHint) {

    public AiSuggestionProperties {
        if (modelHint == null) {
            modelHint = "";
        }
    }
}
