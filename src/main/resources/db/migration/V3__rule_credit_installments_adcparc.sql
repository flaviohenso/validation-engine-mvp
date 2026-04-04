INSERT INTO rule_definitions (code, type, executor_key, params, message)
VALUES (
    'RULE_CREDIT_INSTALLMENTS_ADCPARC',
    'LOCAL',
    'conditional_installment',
    '{"productCodeField":"productCode","installmentField":"installmentCount","fee2Field":"fee2","installmentProductSuffix":"","installmentProductEquals":"CREDIT_INSTALLMENTS","validateInstallmentCountAndFee2":false,"additionalParcelField":"AdcParc","additionalParcelMinOpen":0,"additionalParcelMaxOpen":100,"additionalParcelDigitsOnly":true}'::jsonb,
    'Para o produto CREDIT_INSTALLMENTS o campo AdcParc é obrigatório, numérico (somente dígitos se texto), estritamente entre 0 e 100.'
);

INSERT INTO rule_set_items (rule_set_id, rule_definition_id, sort_order)
SELECT rs.id, rd.id, 6
FROM rule_sets rs
         JOIN rule_definitions rd ON rd.code = 'RULE_CREDIT_INSTALLMENTS_ADCPARC'
WHERE rs.flag = 'VISA'
  AND rs.operation = 'UPDATE_FEE';
