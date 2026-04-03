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
public class HttpMerchantActiveExecutor implements RuleExecutor {

    @Override
    public String key() {
        return "http_merchant_active";
    }

    @Override
    public List<Violation> execute(RuleDefinition rule, ExecutionContext ctx) {
        String merchantField = rule.getParams().path("merchantIdField").asText("merchantId");
        JsonNode mid = ctx.payload().path(merchantField);
        List<Violation> out = new ArrayList<>();
        if (!mid.isTextual() || mid.asText().isBlank()) {
            out.add(new Violation(rule.getCode(), rule.getMessage()));
            return out;
        }
        try {
            BandeiraClient.MerchantStatus st = ctx.bandeiraClient().getMerchantStatus(mid.asText());
            if (st == null || !st.active()) {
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
