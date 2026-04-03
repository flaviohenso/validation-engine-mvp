package com.flaviohenso.validation.web.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import java.time.Instant;
import java.util.List;

public record RuleSetCreateRequest(
        @NotBlank String name,
        @NotBlank String flag,
        @NotBlank String operation,
        Instant publishedAt,
        Boolean active,
        @NotEmpty List<@NotBlank String> ruleCodesInOrder) {}
