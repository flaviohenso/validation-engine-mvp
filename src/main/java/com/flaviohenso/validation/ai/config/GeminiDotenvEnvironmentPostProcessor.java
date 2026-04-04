package com.flaviohenso.validation.ai.config;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.env.EnvironmentPostProcessor;
import org.springframework.core.Ordered;
import org.springframework.core.env.ConfigurableEnvironment;
import org.springframework.core.env.MapPropertySource;
import org.springframework.core.env.MutablePropertySources;
import org.springframework.util.StringUtils;

/**
 * Quando {@code GEMINI_API_KEY} vem do SO como string vazia (ex.: {@code envFile} do VS Code com linha
 * sem valor), o Spring prefere esse valor ao ficheiro {@code .env} importado — a API key fica vazia e o
 * {@code ChatClient} não sobe. Este post-processor aplica chaves do ficheiro com precedência máxima só
 * para entradas em que a propriedade actual não tem texto.
 */
public class GeminiDotenvEnvironmentPostProcessor implements EnvironmentPostProcessor, Ordered {

    static final String PROPERTY_SOURCE_NAME = "optionalDotenvOverride";

    private static final List<String> RELATIVE_PATHS = List.of(".env", ".env/.env");

    @Override
    public void postProcessEnvironment(ConfigurableEnvironment environment, SpringApplication application) {
        Path root = Path.of(System.getProperty("user.dir", "."));
        Map<String, Object> additions = new LinkedHashMap<>();
        for (String relative : RELATIVE_PATHS) {
            Path file = root.resolve(relative);
            if (!Files.isRegularFile(file)) {
                continue;
            }
            mergeLines(file, environment, additions);
        }
        if (additions.isEmpty()) {
            return;
        }
        MutablePropertySources sources = environment.getPropertySources();
        sources.remove(PROPERTY_SOURCE_NAME);
        sources.addFirst(new MapPropertySource(PROPERTY_SOURCE_NAME, additions));
    }

    private static void mergeLines(Path file, ConfigurableEnvironment env, Map<String, Object> out) {
        try {
            for (String line : Files.readAllLines(file, StandardCharsets.UTF_8)) {
                String trimmed = line.trim();
                if (trimmed.isEmpty() || trimmed.startsWith("#")) {
                    continue;
                }
                int eq = trimmed.indexOf('=');
                if (eq <= 0) {
                    continue;
                }
                String key = trimmed.substring(0, eq).trim();
                String value = trimmed.substring(eq + 1).trim();
                if (value.length() >= 2
                        && ((value.startsWith("\"") && value.endsWith("\""))
                                || (value.startsWith("'") && value.endsWith("'")))) {
                    value = value.substring(1, value.length() - 1);
                }
                if (!StringUtils.hasText(key) || out.containsKey(key)) {
                    continue;
                }
                if (StringUtils.hasText(env.getProperty(key))) {
                    continue;
                }
                out.put(key, value);
            }
        } catch (IOException ignored) {
            // ficheiro opcional
        }
    }

    @Override
    public int getOrder() {
        return Ordered.HIGHEST_PRECEDENCE;
    }
}
