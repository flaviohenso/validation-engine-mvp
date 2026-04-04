package com.flaviohenso.validation.ai.support;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.flaviohenso.validation.ai.dto.AiRuleDraftDto;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Extrai JSON do texto do modelo (alguns modelos envolvem o JSON em bloco {@code ```json}).
 */
public final class ModelJsonExtractor {

    private static final Pattern FENCED =
            Pattern.compile("```(?:json)?\\s*([\\s\\S]*?)```", Pattern.CASE_INSENSITIVE);

    private ModelJsonExtractor() {}

    /**
     * Aceita um objeto único ou um array de objetos no formato {@link AiRuleDraftDto}.
     */
    public static List<AiRuleDraftDto> parseDrafts(ObjectMapper mapper, String raw) throws Exception {
        if (raw == null || raw.isBlank()) {
            throw new IllegalArgumentException("Resposta vazia do modelo.");
        }
        String json = unwrapFence(raw.trim());
        JsonNode root = mapper.readTree(json);
        if (root.isObject()) {
            return List.of(mapper.treeToValue(root, AiRuleDraftDto.class));
        }
        if (root.isArray()) {
            if (root.isEmpty()) {
                throw new IllegalArgumentException("Array JSON vazio.");
            }
            List<AiRuleDraftDto> out = new ArrayList<>(root.size());
            for (JsonNode n : root) {
                if (!n.isObject()) {
                    throw new IllegalArgumentException("Cada elemento do array deve ser um objeto.");
                }
                out.add(mapper.treeToValue(n, AiRuleDraftDto.class));
            }
            return List.copyOf(out);
        }
        throw new IllegalArgumentException("JSON deve ser um objeto ou um array de objetos.");
    }

    private static String unwrapFence(String raw) {
        Matcher m = FENCED.matcher(raw);
        if (m.find()) {
            return m.group(1).trim();
        }
        return raw;
    }
}
