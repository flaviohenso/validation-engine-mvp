package com.flaviohenso.validation.web.dto;

import com.fasterxml.jackson.databind.JsonNode;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

public record ValidateRequest(
        @NotBlank String flag, @NotBlank String operation, @NotNull JsonNode payload) {}
