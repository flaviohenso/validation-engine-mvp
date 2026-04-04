package com.flaviohenso.validation.ai.dto;

import java.util.List;

/**
 * Resposta do endpoint de sugestão: rascunho(s), erros de validação server-side e estado do recurso.
 *
 * <p>{@code draft} repete o primeiro elemento de {@code drafts} para compatibilidade com clientes antigos;
 * use {@code drafts} quando o modelo devolver várias regras (JSON array).
 */
public record RuleSuggestionResponse(
        boolean featureEnabled,
        String featureDisabledReason,
        AiRuleDraftDto draft,
        List<AiRuleDraftDto> drafts,
        List<String> validationErrors,
        String rawModelContent) {

    public static RuleSuggestionResponse disabled(String reason) {
        return new RuleSuggestionResponse(false, reason, null, List.of(), List.of(), null);
    }
}
