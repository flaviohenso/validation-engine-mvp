-- A regra só disparava para productCode exato CREDIT_INSTALLMENTS (plural).
-- O payload de exemplo e o MVP usam CREDIT_INSTALLMENT (singular). Passamos a aceitar:
-- - sufixo CREDIT_INSTALLMENT (cobre CREDIT_INSTALLMENT e *CREDIT_INSTALLMENT)
-- - igualdade CREDIT_INSTALLMENTS (plural explícito)

UPDATE rule_definitions
SET params = '{
  "productCodeField": "productCode",
  "installmentField": "installmentCount",
  "fee2Field": "fee2",
  "installmentProductSuffix": "CREDIT_INSTALLMENT",
  "installmentProductEquals": "CREDIT_INSTALLMENTS",
  "validateInstallmentCountAndFee2": false,
  "additionalParcelField": "AdcParc",
  "additionalParcelMinOpen": 0,
  "additionalParcelMaxOpen": 100,
  "additionalParcelDigitsOnly": true
}'::jsonb,
    message = 'Para produto parcelado (CREDIT_INSTALLMENT ou CREDIT_INSTALLMENTS) o campo AdcParc é obrigatório, numérico (somente dígitos se texto), estritamente entre 0 e 100.'
WHERE code = 'RULE_CREDIT_INSTALLMENTS_ADCPARC';
