package com.flaviohenso.validation.web.dto;

import com.flaviohenso.validation.engine.Violation;
import java.util.List;

public record ValidateResponse(String traceId, boolean valid, List<Violation> violations) {}
