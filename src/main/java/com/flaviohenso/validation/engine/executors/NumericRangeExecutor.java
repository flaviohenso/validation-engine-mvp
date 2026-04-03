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
public class NumericRangeExecutor implements RuleExecutor {

    @Override
    public String key() {
        return "numeric_range";
    }

    @Override
    public List<Violation> execute(RuleDefinition rule, ExecutionContext ctx) {
        JsonNode p = rule.getParams();
        String field = p.path("field").asText(null);
        if (field == null || field.isBlank()) {
            throw new IllegalStateException("Parâmetro 'field' obrigatório para numeric_range");
        }
        if (!p.has("min") || !p.has("max")) {
            throw new IllegalStateException("Parâmetros 'min' e 'max' obrigatórios para numeric_range");
        }
        double min = p.get("min").asDouble();
        double max = p.get("max").asDouble();
        JsonNode node = ctx.payload().path(field);
        List<Violation> out = new ArrayList<>();
        if (node == null || node.isMissingNode() || node.isNull()) {
            out.add(new Violation(rule.getCode(), rule.getMessage()));
            return out;
        }
        if (!node.isNumber()) {
            out.add(new Violation(rule.getCode(), rule.getMessage()));
            return out;
        }
        double v = node.asDouble();
        if (v < min || v > max) {
            out.add(new Violation(rule.getCode(), rule.getMessage()));
        }
        return out;
    }
}
