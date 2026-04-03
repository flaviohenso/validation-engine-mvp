package com.flaviohenso.validation.engine.executors;

import com.fasterxml.jackson.databind.JsonNode;
import com.flaviohenso.validation.domain.RuleDefinition;
import com.flaviohenso.validation.engine.ExecutionContext;
import com.flaviohenso.validation.engine.RuleExecutor;
import com.flaviohenso.validation.engine.Violation;
import java.util.ArrayList;
import java.util.List;
import org.springframework.stereotype.Component;

@Component
public class RequiredExecutor implements RuleExecutor {

    @Override
    public String key() {
        return "required";
    }

    @Override
    public List<Violation> execute(RuleDefinition rule, ExecutionContext ctx) {
        String field = rule.getParams().path("field").asText(null);
        if (field == null || field.isBlank()) {
            throw new IllegalStateException("Parâmetro 'field' obrigatório para executor required");
        }
        JsonNode node = ctx.payload().path(field);
        List<Violation> out = new ArrayList<>();
        if (isEmpty(node)) {
            out.add(new Violation(rule.getCode(), rule.getMessage()));
        }
        return out;
    }

    private static boolean isEmpty(JsonNode node) {
        if (node == null || node.isMissingNode() || node.isNull()) {
            return true;
        }
        if (node.isTextual()) {
            return node.asText().isBlank();
        }
        return false;
    }
}
