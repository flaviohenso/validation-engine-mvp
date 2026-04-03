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
public class ConditionalInstallmentExecutor implements RuleExecutor {

    @Override
    public String key() {
        return "conditional_installment";
    }

    @Override
    public List<Violation> execute(RuleDefinition rule, ExecutionContext ctx) {
        JsonNode p = rule.getParams();
        String productField = p.path("productCodeField").asText("productCode");
        String installmentField = p.path("installmentField").asText("installmentCount");
        String fee2Field = p.path("fee2Field").asText("fee2");
        String suffix = p.path("installmentProductSuffix").asText("CREDIT_INSTALLMENT");

        JsonNode payload = ctx.payload();
        JsonNode productCode = payload.path(productField);
        JsonNode installmentCount = payload.path(installmentField);
        JsonNode fee2 = payload.path(fee2Field);

        boolean installmentProduct =
                productCode.isTextual() && productCode.asText().endsWith(suffix);
        boolean installmentProvided =
                !installmentCount.isMissingNode() && !installmentCount.isNull();

        List<Violation> out = new ArrayList<>();
        if (!installmentProduct && !installmentProvided) {
            return out;
        }

        if (!installmentCount.isNumber() || !installmentCount.canConvertToInt()) {
            out.add(new Violation(rule.getCode(), rule.getMessage()));
            return out;
        }
        int inst = installmentCount.asInt();
        if (inst < 2) {
            out.add(new Violation(rule.getCode(), rule.getMessage()));
            return out;
        }
        if (fee2.isMissingNode() || fee2.isNull()) {
            out.add(new Violation(rule.getCode(), rule.getMessage()));
            return out;
        }
        return out;
    }
}
