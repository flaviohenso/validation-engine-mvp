package com.flaviohenso.validation.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "bandeira")
public record BandeiraProperties(String baseUrl, int connectTimeoutMs, int readTimeoutMs) {}
