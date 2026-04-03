INSERT INTO rule_definitions (code, type, executor_key, params, message)
VALUES
    ('RULE_FEE1_REQUIRED', 'LOCAL', 'required',
     '{"field":"fee1"}',
     'Taxa principal (fee1) é obrigatória.'),
    ('RULE_FEE1_PERCENT_RANGE', 'LOCAL', 'numeric_range',
     '{"field":"fee1","min":0,"max":100}',
     'fee1 deve estar entre 0 e 100.'),
    ('RULE_INSTALLMENT_FIELDS', 'LOCAL', 'conditional_installment',
     '{"productCodeField":"productCode","installmentField":"installmentCount","fee2Field":"fee2","installmentProductSuffix":"CREDIT_INSTALLMENT"}',
     'Para produto parcelado ou quando installmentCount é informado, informe installmentCount (inteiro ≥ 2) e fee2.'),
    ('RULE_MERCHANT_ACTIVE', 'EXTERNAL', 'http_merchant_active',
     '{"merchantIdField":"merchantId"}',
     'Estabelecimento não está ativo na bandeira.'),
    ('RULE_PRODUCT_ENROLLED', 'EXTERNAL', 'http_product_enrolled',
     '{"merchantIdField":"merchantId","productCodeField":"productCode"}',
     'Produto não habilitado para este estabelecimento na bandeira.');

INSERT INTO rule_sets (name, flag, operation, published_at, active)
VALUES ('VISA — atualização de taxa', 'VISA', 'UPDATE_FEE', NOW(), TRUE);

INSERT INTO rule_set_items (rule_set_id, rule_definition_id, sort_order)
SELECT rs.id, rd.id, v.ord
FROM rule_sets rs
         CROSS JOIN (VALUES
                         (1, 'RULE_FEE1_REQUIRED'),
                         (2, 'RULE_FEE1_PERCENT_RANGE'),
                         (3, 'RULE_INSTALLMENT_FIELDS'),
                         (4, 'RULE_MERCHANT_ACTIVE'),
                         (5, 'RULE_PRODUCT_ENROLLED')) AS v(ord, code)
         JOIN rule_definitions rd ON rd.code = v.code
WHERE rs.flag = 'VISA'
  AND rs.operation = 'UPDATE_FEE';
