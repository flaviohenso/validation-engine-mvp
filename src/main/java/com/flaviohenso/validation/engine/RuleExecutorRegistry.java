package com.flaviohenso.validation.engine;

import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.springframework.stereotype.Component;

@Component
public class RuleExecutorRegistry {

    private final Map<String, RuleExecutor> byKey;

    public RuleExecutorRegistry(List<RuleExecutor> executors) {
        this.byKey = executors.stream().collect(Collectors.toMap(RuleExecutor::key, Function.identity()));
    }

    public RuleExecutor get(String executorKey) {
        RuleExecutor ex = byKey.get(executorKey);
        if (ex == null) {
            throw new IllegalStateException("Executor não registrado: " + executorKey);
        }
        return ex;
    }
}
