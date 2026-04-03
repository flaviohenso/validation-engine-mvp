package com.flaviohenso.validation.engine.executors;

import com.fasterxml.jackson.databind.JsonNode;
import com.flaviohenso.validation.domain.RuleDefinition;
import com.flaviohenso.validation.engine.ExecutionContext;
import com.flaviohenso.validation.engine.RuleExecutor;
import com.flaviohenso.validation.engine.Violation;
import com.flaviohenso.validation.integration.BandeiraClient;
import com.flaviohenso.validation.integration.BandeiraIntegrationException;
import java.util.ArrayList;
import java.util.List;
import org.springframework.stereotype.Component;

@Component
public class HttpProductEnrolledExecutor implements RuleExecutor {

    @Override
    public String key() {
        return "http_product_enrolled";
    }

    @Override
    public List<Violation> execute(RuleDefinition rule, ExecutionContext ctx) {
        JsonNode p = rule.getParams();
        String merchantField = p.path("merchantIdField").asText("merchantId");
        String productField = p.path("productCodeField").asText("productCode");
        JsonNode mid = ctx.payload().path(merchantField);
        JsonNode pid = ctx.payload().path(productField);
        List<Violation> out = new ArrayList<>();
        if (!mid.isTextual() || mid.asText().isBlank() || !pid.isTextual() || pid.asText().isBlank()) {
            out.add(new Violation(rule.getCode(), rule.getMessage()));
            return out;
        }
        try {
            BandeiraClient.ProductEnrollment en =
                    ctx.bandeiraClient().getProductEnrollment(mid.asText(), pid.asText());
            if (en == null || !en.enrolledForPricing()) {
                out.add(new Violation(rule.getCode(), rule.getMessage()));
            }
        } catch (BandeiraIntegrationException e) {
            out.add(new Violation(
                    rule.getCode(),
                    rule.getMessage() + " (" + e.getMessage() + ")"));
        }
        return out;
    }
}
