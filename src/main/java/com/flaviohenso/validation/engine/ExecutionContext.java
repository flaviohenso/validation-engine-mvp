package com.flaviohenso.validation.engine;

import com.fasterxml.jackson.databind.JsonNode;
import com.flaviohenso.validation.integration.BandeiraClient;

public record ExecutionContext(JsonNode payload, String traceId, BandeiraClient bandeiraClient) {}
