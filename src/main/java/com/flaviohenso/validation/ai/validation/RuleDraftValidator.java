package com.flaviohenso.validation.ai.validation;

import com.fasterxml.jackson.databind.JsonNode;
import com.flaviohenso.validation.ai.catalog.ExecutorCatalog;
import com.flaviohenso.validation.ai.dto.AiRuleDraftDto;
import java.util.ArrayList;
import java.util.List;
import org.springframework.stereotype.Component;

/**
 * Validação <strong>determinística</strong> do rascunho retornado pela LLM. Nenhuma regra persiste sem
 * passar por aqui (no fluxo completo admin → este validador → {@code RuleDefinitionRepository}).
 *
 * <p>Neste MVP o endpoint de sugestão só retorna o resultado da validação; a persistência pode ser
 * implementada depois chamando o mesmo componente.
 */
@Component
public class RuleDraftValidator {

    public List<String> validate(AiRuleDraftDto draft) {
        List<String> errors = new ArrayList<>();
        if (draft == null) {
            errors.add("Rascunho ausente.");
            return errors;
        }
        if (Boolean.TRUE.equals(draft.needsClarification())) {
            errors.add("Modelo indicou necessidade de esclarecimento; não use este rascunho até revisar. Notas: "
                    + (draft.clarificationNotes() != null ? draft.clarificationNotes() : "(não informado)"));
        }
        String key = draft.executorKey();
        if (key == null || key.isBlank()) {
            errors.add("executorKey é obrigatório.");
            return errors;
        }
        if (!ExecutorCatalog.knownExecutorKeys().contains(key)) {
            errors.add("executorKey desconhecido: " + key + ". Valores permitidos: "
                    + ExecutorCatalog.knownExecutorKeys());
        }
        JsonNode params = draft.params();
        if (params == null || params.isNull() || !params.isObject()) {
            errors.add("params deve ser um objeto JSON.");
        }
        if (draft.message() == null || draft.message().isBlank()) {
            errors.add("message é obrigatória (texto da violação para o usuário final).");
        }
        if (!errors.isEmpty()) {
            return errors;
        }
        errors.addAll(validateParamsForExecutor(key, params));
        return errors;
    }

    private List<String> validateParamsForExecutor(String executorKey, JsonNode params) {
        List<String> e = new ArrayList<>();
        switch (executorKey) {
            case "required" -> {
                if (!textParam(params, "field")) {
                    e.add("required: params.field é obrigatório e não vazio.");
                }
            }
            case "numeric_range" -> {
                if (!textParam(params, "field")) {
                    e.add("numeric_range: params.field obrigatório.");
                }
                if (!params.has("min") || !params.get("min").isNumber()) {
                    e.add("numeric_range: params.min numérico obrigatório.");
                }
                if (!params.has("max") || !params.get("max").isNumber()) {
                    e.add("numeric_range: params.max numérico obrigatório.");
                }
            }
            case "conditional_installment" -> {
                // Parâmetros são opcionais com defaults no executor; objeto não nulo basta.
                if (!params.isObject()) {
                    e.add("conditional_installment: params deve ser objeto JSON.");
                }
            }
            case "http_merchant_active" -> {
                if (!textParam(params, "merchantIdField")) {
                    e.add("http_merchant_active: params.merchantIdField obrigatório.");
                }
            }
            case "http_product_enrolled" -> {
                if (!textParam(params, "merchantIdField")) {
                    e.add("http_product_enrolled: params.merchantIdField obrigatório.");
                }
                if (!textParam(params, "productCodeField")) {
                    e.add("http_product_enrolled: params.productCodeField obrigatório.");
                }
            }
            default -> {
                /* coberto por knownExecutorKeys */
            }
        }
        return e;
    }

    private static boolean textParam(JsonNode params, String name) {
        if (params == null || !params.has(name)) {
            return false;
        }
        JsonNode n = params.get(name);
        return n.isTextual() && !n.asText().isBlank();
    }
}
