package com.flaviohenso.validation.ai.dto;

import jakarta.validation.constraints.NotBlank;

/**
 * Entrada do endpoint de sugestão: texto livre do usuário e contexto opcional para reduzir ambiguidade.
 */
public record RuleSuggestionRequest(
        @NotBlank String naturalLanguage,
        /** Ex.: VISA — ajuda a contextualizar mensagens. */
        String flagHint,
        /** Ex.: UPDATE_FEE */
        String operationHint,
        /** JSON opcional: exemplo de payload que o usuário costuma validar. */
        String payloadSampleJson) {}
