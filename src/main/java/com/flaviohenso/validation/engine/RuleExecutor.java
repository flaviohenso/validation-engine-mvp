package com.flaviohenso.validation.engine;

import com.flaviohenso.validation.domain.RuleDefinition;
import java.util.List;

public interface RuleExecutor {

    String key();

    List<Violation> execute(RuleDefinition rule, ExecutionContext ctx);
}
