package com.flaviohenso.validation.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.flaviohenso.validation.domain.RuleDefinition;
import com.flaviohenso.validation.domain.RuleSet;
import com.flaviohenso.validation.domain.RuleSetItem;
import com.flaviohenso.validation.engine.ExecutionContext;
import com.flaviohenso.validation.engine.RuleExecutor;
import com.flaviohenso.validation.engine.RuleExecutorRegistry;
import com.flaviohenso.validation.engine.Violation;
import com.flaviohenso.validation.integration.BandeiraClient;
import com.flaviohenso.validation.repository.RuleSetRepository;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class ValidationService {

    private static final Logger log = LoggerFactory.getLogger(ValidationService.class);

    private final RuleSetRepository ruleSetRepository;
    private final RuleExecutorRegistry executorRegistry;
    private final BandeiraClient bandeiraClient;

    @Transactional(readOnly = true)
    public ValidationResult validate(String flag, String operation, JsonNode payload) {
        String traceId = UUID.randomUUID().toString();
        RuleSet ruleSet = ruleSetRepository
                .findFirstByFlagAndOperationAndActiveTrueOrderByPublishedAtDesc(flag, operation)
                .orElseThrow(() -> new RuleSetNotFoundException(flag, operation));

        ExecutionContext ctx = new ExecutionContext(payload, traceId, bandeiraClient);
        List<Violation> violations = new ArrayList<>();
        for (RuleSetItem item : ruleSet.getItems()) {
            RuleDefinition def = item.getRuleDefinition();
            RuleExecutor executor = executorRegistry.get(def.getExecutorKey());
            violations.addAll(executor.execute(def, ctx));
        }

        boolean valid = violations.isEmpty();
        log.info("validation traceId={} flag={} operation={} valid={} violations={}",
                traceId, flag, operation, valid, violations.size());

        return new ValidationResult(traceId, valid, violations);
    }

    public record ValidationResult(String traceId, boolean valid, List<Violation> violations) {}
}
