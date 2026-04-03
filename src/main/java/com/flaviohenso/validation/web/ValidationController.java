package com.flaviohenso.validation.web;

import com.flaviohenso.validation.service.ValidationService;
import com.flaviohenso.validation.web.dto.ValidateRequest;
import com.flaviohenso.validation.web.dto.ValidateResponse;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1")
@RequiredArgsConstructor
public class ValidationController {

    private final ValidationService validationService;

    @PostMapping("/validate")
    public ResponseEntity<ValidateResponse> validate(@Valid @RequestBody ValidateRequest request) {
        var result = validationService.validate(request.flag(), request.operation(), request.payload());
        return ResponseEntity.ok(new ValidateResponse(
                result.traceId(), result.valid(), result.violations()));
    }
}
