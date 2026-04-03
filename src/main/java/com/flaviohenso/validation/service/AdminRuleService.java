package com.flaviohenso.validation.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.flaviohenso.validation.domain.RuleDefinition;
import com.flaviohenso.validation.domain.RuleSet;
import com.flaviohenso.validation.domain.RuleSetItem;
import com.flaviohenso.validation.domain.RuleType;
import com.flaviohenso.validation.repository.RuleDefinitionRepository;
import com.flaviohenso.validation.repository.RuleSetRepository;
import com.flaviohenso.validation.web.dto.RuleDefinitionRequest;
import com.flaviohenso.validation.web.dto.RuleSetCreateRequest;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class AdminRuleService {

    private final RuleDefinitionRepository definitionRepository;
    private final RuleSetRepository ruleSetRepository;

    @Transactional(readOnly = true)
    public List<RuleDefinition> listDefinitions() {
        return definitionRepository.findAll();
    }

    @Transactional
    public RuleDefinition createDefinition(RuleDefinitionRequest req) {
        if (definitionRepository.existsByCode(req.code())) {
            throw new DuplicateCodeException(req.code());
        }
        RuleDefinition d = new RuleDefinition();
        d.setCode(req.code());
        d.setType(req.type());
        d.setExecutorKey(req.executorKey());
        d.setParams(req.params());
        d.setMessage(req.message());
        d.setCreatedAt(Instant.now());
        return definitionRepository.save(d);
    }

    @Transactional
    public RuleDefinition updateDefinition(Long id, RuleDefinitionRequest req) {
        RuleDefinition d = definitionRepository.findById(id).orElseThrow(() -> new NotFoundException("Regra", id));
        d.setType(req.type());
        d.setExecutorKey(req.executorKey());
        d.setParams(req.params());
        d.setMessage(req.message());
        return definitionRepository.save(d);
    }

    @Transactional(readOnly = true)
    public List<RuleSet> listRuleSets() {
        return ruleSetRepository.findAllFetched();
    }

    @Transactional
    public RuleSet createRuleSet(RuleSetCreateRequest req) {
        RuleSet rs = new RuleSet();
        rs.setName(req.name());
        rs.setFlag(req.flag());
        rs.setOperation(req.operation());
        rs.setPublishedAt(req.publishedAt() != null ? req.publishedAt() : Instant.now());
        rs.setActive(req.active() != null ? req.active() : Boolean.TRUE);
        rs.setItems(new ArrayList<>());
        int order = 1;
        for (String code : req.ruleCodesInOrder()) {
            RuleDefinition def = definitionRepository
                    .findByCode(code)
                    .orElseThrow(() -> new NotFoundException("RuleDefinition code=" + code, null));
            RuleSetItem item = new RuleSetItem();
            item.setRuleSet(rs);
            item.setRuleDefinition(def);
            item.setSortOrder(order++);
            rs.getItems().add(item);
        }
        return ruleSetRepository.save(rs);
    }

    @Transactional
    public RuleSet publishRuleSet(Long id) {
        RuleSet target = ruleSetRepository.findById(id).orElseThrow(() -> new NotFoundException("RuleSet", id));
        ruleSetRepository
                .findFirstByFlagAndOperationAndActiveTrueOrderByPublishedAtDesc(target.getFlag(), target.getOperation())
                .ifPresent(current -> {
                    if (!current.getId().equals(target.getId())) {
                        current.setActive(false);
                        ruleSetRepository.save(current);
                    }
                });
        target.setActive(true);
        target.setPublishedAt(Instant.now());
        return ruleSetRepository.save(target);
    }

    public static class NotFoundException extends RuntimeException {
        public NotFoundException(String entity, Object id) {
            super(id != null ? "%s não encontrado: %s".formatted(entity, id) : entity);
        }
    }

    public static class DuplicateCodeException extends RuntimeException {
        public DuplicateCodeException(String code) {
            super("Código já existe: " + code);
        }
    }
}
