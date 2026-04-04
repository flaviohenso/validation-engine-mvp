package com.flaviohenso.validation.ai.exception;

/** Falha ao obter ou interpretar resposta da LLM (rede, formato, quota, etc.). */
public class RuleSuggestionException extends RuntimeException {

    public RuleSuggestionException(String message) {
        super(message);
    }

    public RuleSuggestionException(String message, Throwable cause) {
        super(message, cause);
    }
}
