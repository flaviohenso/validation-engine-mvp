package com.flaviohenso.validation.ai.config;

import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Configuration;

@Configuration
@EnableConfigurationProperties(AiSuggestionProperties.class)
public class AiModuleConfiguration {}
