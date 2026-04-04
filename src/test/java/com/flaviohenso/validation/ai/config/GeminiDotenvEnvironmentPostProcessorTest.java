package com.flaviohenso.validation.ai.config;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.boot.SpringApplication;
import java.util.Map;
import org.springframework.core.env.MapPropertySource;
import org.springframework.core.env.StandardEnvironment;

class GeminiDotenvEnvironmentPostProcessorTest {

    @TempDir
    Path tempDir;

    @Test
    void fillsGeminiWhenEnvironmentHasEmptyString() throws IOException {
        Path dotenv = tempDir.resolve(".env");
        Files.writeString(dotenv, "GEMINI_API_KEY=secret-from-file\n", StandardCharsets.UTF_8);

        StandardEnvironment env = new StandardEnvironment();
        env.getPropertySources().addLast(new MapPropertySource("mockEnv", Map.of("GEMINI_API_KEY", "")));

        System.setProperty("user.dir", tempDir.toString());
        try {
            new GeminiDotenvEnvironmentPostProcessor().postProcessEnvironment(env, new SpringApplication());
            assertThat(env.getProperty("GEMINI_API_KEY")).isEqualTo("secret-from-file");
        } finally {
            System.clearProperty("user.dir");
        }
    }
}
