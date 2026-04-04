package com.flaviohenso.validation.ai.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.databind.JsonNode;

/**
 * Formato esperado na resposta do modelo (mapeamento Jackson via
 * {@link org.springframework.ai.chat.client.ChatClient.CallResponseSpec#entity(Class)} ou parse manual).
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public record AiRuleDraftDto(
        String suggestedCode,
        String executorKey,
        JsonNode params,
        String message,
        Boolean needsClarification,
        String clarificationNotes) {}
