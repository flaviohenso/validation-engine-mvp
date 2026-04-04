package com.flaviohenso.validation.ai.web;

import com.flaviohenso.validation.ai.dto.RuleSuggestionRequest;
import com.flaviohenso.validation.ai.dto.RuleSuggestionResponse;
import com.flaviohenso.validation.ai.service.RuleSuggestionService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * API de <strong>pré-visualização</strong> de regra a partir de texto natural. Não persiste no banco;
 * o cliente deve revisar {@code drafts} (ou {@code draft} para o primeiro) e {@code validationErrors} antes de chamar o CRUD admin existente.
 */
@RestController
@RequestMapping("/api/v1/admin")
@RequiredArgsConstructor
public class RuleSuggestionController {

    private final RuleSuggestionService ruleSuggestionService;

    @PostMapping("/rule-suggestions")
    public ResponseEntity<RuleSuggestionResponse> suggest(@Valid @RequestBody RuleSuggestionRequest request) {
        return ResponseEntity.ok(ruleSuggestionService.suggest(request));
    }
}
