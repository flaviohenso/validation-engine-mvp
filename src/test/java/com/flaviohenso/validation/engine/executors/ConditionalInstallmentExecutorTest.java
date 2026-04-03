package com.flaviohenso.validation.engine.executors;

import static org.assertj.core.api.Assertions.assertThat;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.flaviohenso.validation.domain.RuleDefinition;
import com.flaviohenso.validation.domain.RuleType;
import com.flaviohenso.validation.engine.ExecutionContext;
import com.flaviohenso.validation.integration.BandeiraClient;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;

class ConditionalInstallmentExecutorTest {

    private final ConditionalInstallmentExecutor executor = new ConditionalInstallmentExecutor();
    private final ObjectMapper mapper = new ObjectMapper();

    @Test
    void classicProduct_skipsRule() throws Exception {
        var rule = baseRule();
        var payload = mapper.readTree(
                """
                {"productCode":"CREDIT_CLASSIC","installmentCount":null,"fee2":null}
                """);
        assertThat(executor.execute(rule, ctx(payload))).isEmpty();
    }

    @Test
    void installmentProduct_missingFields_isViolation() throws Exception {
        var rule = baseRule();
        var payload = mapper.readTree(
                """
                {"productCode":"CREDIT_INSTALLMENT","installmentCount":null,"fee2":null}
                """);
        assertThat(executor.execute(rule, ctx(payload))).hasSize(1);
    }

    @Test
    void installmentProduct_valid_noViolation() throws Exception {
        var rule = baseRule();
        var payload = mapper.readTree(
                """
                {"productCode":"CREDIT_INSTALLMENT","installmentCount":12,"fee2":0.5}
                """);
        assertThat(executor.execute(rule, ctx(payload))).isEmpty();
    }

    private static ExecutionContext ctx(com.fasterxml.jackson.databind.JsonNode payload) {
        return new ExecutionContext(payload, "t1", Mockito.mock(BandeiraClient.class));
    }

    private RuleDefinition baseRule() throws Exception {
        RuleDefinition r = new RuleDefinition();
        r.setCode("RULE_INSTALLMENT_FIELDS");
        r.setType(RuleType.LOCAL);
        r.setExecutorKey("conditional_installment");
        r.setParams(mapper.readTree(
                "{\"productCodeField\":\"productCode\",\"installmentField\":\"installmentCount\","
                        + "\"fee2Field\":\"fee2\",\"installmentProductSuffix\":\"CREDIT_INSTALLMENT\"}"));
        r.setMessage("msg");
        return r;
    }
}
