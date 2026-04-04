package com.flaviohenso.validation.ai.config;

import lombok.extern.slf4j.Slf4j;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.model.ChatModel;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.ApplicationListener;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;
import org.springframework.core.env.Environment;

/**
 * Ajuda a diagnosticar Gemini / Spring AI: chave, {@link ChatModel} e {@link ChatClient.Builder}.
 */
@Configuration
@Profile("ai")
@Slf4j
public class AiStartupDiagnostics implements ApplicationListener<ApplicationReadyEvent> {

    private final Environment environment;
    private final ObjectProvider<ChatClient.Builder> chatClientBuilderProvider;
    private final ObjectProvider<ChatModel> chatModelProvider;

    public AiStartupDiagnostics(
            Environment environment,
            ObjectProvider<ChatClient.Builder> chatClientBuilderProvider,
            ObjectProvider<ChatModel> chatModelProvider) {
        this.environment = environment;
        this.chatClientBuilderProvider = chatClientBuilderProvider;
        this.chatModelProvider = chatModelProvider;
    }

    @Override
    public void onApplicationEvent(ApplicationReadyEvent event) {
        String key = environment.getProperty("spring.ai.google.genai.api-key");
        boolean keyPresent = key != null && !key.isBlank();
        boolean modelPresent = chatModelProvider.getIfAvailable() != null;
        boolean builderPresent = chatClientBuilderProvider.getIfAvailable() != null;
        if (!keyPresent) {
            log.warn(
                    "Perfil `ai` ativo mas spring.ai.google.genai.api-key está vazio. "
                            + "Defina GEMINI_API_KEY (ou SPRING_AI_GOOGLE_GENAI_API_KEY) no ambiente do processo "
                            + "que inicia o Spring Boot — o mesmo que atende o Postman.");
        } else {
            log.info(
                    "Spring AI: api-key configurada ({}), ChatModel: {}, ChatClient.Builder: {}",
                    maskTail(key),
                    modelPresent,
                    builderPresent);
        }
        if (keyPresent && (!modelPresent || !builderPresent)) {
            log.warn(
                    "api-key presente mas ChatModel ou ChatClient.Builder ausente; confirme spring.ai.model.chat=google-genai e o starter Google GenAI.");
        }
    }

    private static String maskTail(String key) {
        if (key.length() <= 8) {
            return "***";
        }
        return "***" + key.substring(key.length() - 4);
    }
}
