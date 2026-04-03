package com.flaviohenso.validation.web;

import com.flaviohenso.validation.domain.RuleDefinition;
import com.flaviohenso.validation.domain.RuleSet;
import com.flaviohenso.validation.service.AdminRuleService;
import com.flaviohenso.validation.web.dto.RuleDefinitionRequest;
import com.flaviohenso.validation.web.dto.RuleSetCreateRequest;
import jakarta.validation.Valid;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/admin")
@RequiredArgsConstructor
public class AdminRuleController {

    private final AdminRuleService adminRuleService;

    @GetMapping("/rule-definitions")
    public List<RuleDefinition> listDefinitions() {
        return adminRuleService.listDefinitions();
    }

    @PostMapping("/rule-definitions")
    public ResponseEntity<RuleDefinition> createDefinition(@Valid @RequestBody RuleDefinitionRequest req) {
        return ResponseEntity.status(HttpStatus.CREATED).body(adminRuleService.createDefinition(req));
    }

    @PutMapping("/rule-definitions/{id}")
    public RuleDefinition updateDefinition(
            @PathVariable Long id, @Valid @RequestBody RuleDefinitionRequest req) {
        return adminRuleService.updateDefinition(id, req);
    }

    @GetMapping("/rule-sets")
    public List<RuleSet> listRuleSets() {
        return adminRuleService.listRuleSets();
    }

    @PostMapping("/rule-sets")
    public ResponseEntity<RuleSet> createRuleSet(@Valid @RequestBody RuleSetCreateRequest req) {
        return ResponseEntity.status(HttpStatus.CREATED).body(adminRuleService.createRuleSet(req));
    }

    @PostMapping("/rule-sets/{id}/publish")
    public RuleSet publish(@PathVariable Long id) {
        return adminRuleService.publishRuleSet(id);
    }
}
