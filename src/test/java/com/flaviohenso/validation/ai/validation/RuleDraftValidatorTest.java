package com.flaviohenso.validation.ai.validation;

import static org.assertj.core.api.Assertions.assertThat;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.flaviohenso.validation.ai.dto.AiRuleDraftDto;
import org.junit.jupiter.api.Test;

class RuleDraftValidatorTest {

    private final RuleDraftValidator validator = new RuleDraftValidator();
    private final ObjectMapper mapper = new ObjectMapper();

    @Test
    void required_valid() throws Exception {
        var draft = new AiRuleDraftDto(
                "RULE_X",
                "required",
                mapper.readTree("{\"field\":\"fee1\"}"),
                "Campo obrigatório",
                false,
                null);
        assertThat(validator.validate(draft)).isEmpty();
    }

    @Test
    void required_missingField() throws Exception {
        var draft = new AiRuleDraftDto(
                null,
                "required",
                mapper.readTree("{}"),
                "msg",
                false,
                null);
        assertThat(validator.validate(draft)).isNotEmpty();
    }

    @Test
    void unknownExecutor() throws Exception {
        var draft = new AiRuleDraftDto(
                null,
                "unknown_key",
                mapper.readTree("{\"x\":1}"),
                "msg",
                false,
                null);
        assertThat(validator.validate(draft)).anyMatch(s -> s.contains("desconhecido"));
    }
}
