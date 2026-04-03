package com.flaviohenso.validation.engine.executors;

import static org.assertj.core.api.Assertions.assertThat;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.flaviohenso.validation.domain.RuleDefinition;
import com.flaviohenso.validation.domain.RuleType;
import com.flaviohenso.validation.engine.ExecutionContext;
import com.flaviohenso.validation.integration.BandeiraClient;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;

class RequiredExecutorTest {

    private final RequiredExecutor executor = new RequiredExecutor();
    private final ObjectMapper mapper = new ObjectMapper();

    @Test
    void fee1Missing_isViolation() throws Exception {
        RuleDefinition rule = rule("{\"field\":\"fee1\"}");
        var ctx = ctx(mapper.readTree("{\"merchantId\":\"x\"}"));
        assertThat(executor.execute(rule, ctx)).hasSize(1);
    }

    @Test
    void fee1Present_noViolation() throws Exception {
        RuleDefinition rule = rule("{\"field\":\"fee1\"}");
        var ctx = ctx(mapper.readTree("{\"fee1\":2.5}"));
        assertThat(executor.execute(rule, ctx)).isEmpty();
    }

    private static ExecutionContext ctx(com.fasterxml.jackson.databind.JsonNode payload) {
        return new ExecutionContext(payload, "t1", Mockito.mock(BandeiraClient.class));
    }

    private RuleDefinition rule(String paramsJson) throws Exception {
        RuleDefinition r = new RuleDefinition();
        r.setCode("RULE_FEE1_REQUIRED");
        r.setType(RuleType.LOCAL);
        r.setExecutorKey("required");
        r.setParams(mapper.readTree(paramsJson));
        r.setMessage("msg");
        return r;
    }
}
