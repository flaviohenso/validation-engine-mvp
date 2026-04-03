package com.flaviohenso.validation.web.dto;

import com.fasterxml.jackson.databind.JsonNode;
import com.flaviohenso.validation.domain.RuleType;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

public record RuleDefinitionRequest(
        @NotBlank String code,
        @NotNull RuleType type,
        @NotBlank String executorKey,
        @NotNull JsonNode params,
        @NotBlank String message) {}
