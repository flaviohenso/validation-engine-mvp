package com.flaviohenso.validation.service;

public class RuleSetNotFoundException extends RuntimeException {

    public RuleSetNotFoundException(String flag, String operation) {
        super("Nenhum pacote de regras ativo para flag=%s e operation=%s".formatted(flag, operation));
    }
}
