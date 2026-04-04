package com.flaviohenso.validation.engine.executors;

import com.fasterxml.jackson.databind.JsonNode;
import com.flaviohenso.validation.domain.RuleDefinition;
import com.flaviohenso.validation.engine.ExecutionContext;
import com.flaviohenso.validation.engine.RuleExecutor;
import com.flaviohenso.validation.engine.Violation;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Pattern;
import org.springframework.stereotype.Component;

/**
 * Executor condicional para regras de <strong>parcelamento</strong> e campos numéricos adicionais
 * associados a produtos específicos.
 *
 * <p><strong>Parâmetros em {@code params} (JSON):</strong>
 *
 * <ul>
 *   <li>{@code productCodeField} — campo do código do produto (default {@code productCode}).
 *   <li>{@code installmentField} — campo de quantidade de parcelas (default {@code installmentCount}).
 *   <li>{@code fee2Field} — segunda taxa (default {@code fee2}).
 *   <li>{@code installmentProductSuffix} — se não vazio, produto “parcelado” quando o código
 *       <em>termina com</em> esse sufixo (default {@code CREDIT_INSTALLMENT}). Se vazio, essa
 *       condição é ignorada.
 *   <li>{@code installmentProductEquals} — se não vazio, produto coincide por <em>igualdade exata</em>
 *       ao código (ex.: {@code CREDIT_INSTALLMENTS}). Pode combinar com sufixo (OR lógico).
 *   <li>{@code validateInstallmentCountAndFee2} — default {@code true}: quando a regra se aplica,
 *       valida inteiro ≥ 2 em {@code installmentField} e {@code fee2} não nulo. {@code false} desliga
 *       esse bloco (uso típico: só {@code AdcParc}).
 *   <li>{@code additionalParcelField} — se não vazio, valida esse campo: obrigatório, estritamente
 *       entre {@code additionalParcelMinOpen} e {@code additionalParcelMaxOpen} (default {@code 0}
 *       e {@code 100} → aceita só valores {@code > 0} e {@code < 100}).
 *   <li>{@code additionalParcelDigitsOnly} — default {@code true}: valor deve ser número JSON
 *       <em>integral</em> ou texto com <em>somente dígitos</em> (rejeita alfanumérico misto, decimais
 *       como número JSON, etc.). {@code false} aceita qualquer número JSON ou texto parseável como
 *       {@code double} no intervalo aberto.
 * </ul>
 *
 * <p><strong>Modo “somente campo adicional”:</strong> com {@code validateInstallmentCountAndFee2=false}
 * e {@code additionalParcelField} preenchido, a regra <em>só</em> dispara quando o produto casa com
 * sufixo ou igualdade — não basta ter {@code installmentCount} preenchido em outro produto (evita
 * exigir {@code AdcParc} em {@code CREDIT_CLASSIC} só porque veio parcela no payload).
 *
 * <p><strong>Registro:</strong> {@link #key()} = {@code conditional_installment}.
 */
@Component
public class ConditionalInstallmentExecutor implements RuleExecutor {

    private static final Pattern DIGITS_ONLY = Pattern.compile("^[0-9]+$");

    @Override
    public String key() {
        return "conditional_installment";
    }

    @Override
    public List<Violation> execute(RuleDefinition rule, ExecutionContext ctx) {
        JsonNode p = rule.getParams();
        String productField = p.path("productCodeField").asText("productCode");
        String installmentField = p.path("installmentField").asText("installmentCount");
        String fee2Field = p.path("fee2Field").asText("fee2");
        String suffix = p.path("installmentProductSuffix").asText("CREDIT_INSTALLMENT");
        String productEquals = p.path("installmentProductEquals").asText("");
        boolean validateLegacy = p.path("validateInstallmentCountAndFee2").asBoolean(true);
        String additionalField = p.path("additionalParcelField").asText("");
        double minOpen = p.path("additionalParcelMinOpen").asDouble(0.0);
        double maxOpen = p.path("additionalParcelMaxOpen").asDouble(100.0);
        boolean digitsOnly = p.path("additionalParcelDigitsOnly").asBoolean(true);

        JsonNode payload = ctx.payload();
        JsonNode productCode = payload.path(productField);
        JsonNode installmentCount = payload.path(installmentField);
        JsonNode fee2 = payload.path(fee2Field);

        boolean bySuffix =
                productCode.isTextual() && !suffix.isBlank() && productCode.asText().endsWith(suffix);
        boolean byEquals =
                productCode.isTextual() && !productEquals.isBlank() && productCode.asText().equals(productEquals);
        boolean installmentProduct = bySuffix || byEquals;

        boolean installmentProvided =
                !installmentCount.isMissingNode() && !installmentCount.isNull();

        boolean additionalOnlyMode = !additionalField.isBlank() && !validateLegacy;

        List<Violation> out = new ArrayList<>();
        if (additionalOnlyMode) {
            if (!installmentProduct) {
                return out;
            }
        } else {
            if (!installmentProduct && !installmentProvided) {
                return out;
            }
        }

        if (validateLegacy) {
            if (!installmentCount.isNumber() || !installmentCount.canConvertToInt()) {
                out.add(v(rule));
                return out;
            }
            int inst = installmentCount.asInt();
            if (inst < 2) {
                out.add(v(rule));
                return out;
            }
            if (fee2.isMissingNode() || fee2.isNull()) {
                out.add(v(rule));
                return out;
            }
        }

        if (!additionalField.isBlank()) {
            JsonNode adc = payload.path(additionalField);
            if (!validateAdditionalParcel(adc, minOpen, maxOpen, digitsOnly)) {
                out.add(v(rule));
            }
        }

        return out;
    }

    private static Violation v(RuleDefinition rule) {
        return new Violation(rule.getCode(), rule.getMessage());
    }

    /**
     * Valor numérico estrito: exclusivo de {@code minOpen} e {@code maxOpen} (ex.: 0 e 100 →
     * aceita apenas entre 0 e 100, não inclusive).
     *
     * <p>Se {@code digitsOnly}: número JSON deve ser integral; string deve conter somente dígitos
     * (nada alfanumérico misto — rejeita letras e sinais), depois interpretada como inteiro para o
     * intervalo.
     */
    private static boolean validateAdditionalParcel(
            JsonNode node, double minOpen, double maxOpen, boolean digitsOnly) {
        if (node.isMissingNode() || node.isNull()) {
            return false;
        }
        if (node.isTextual() && node.asText().isBlank()) {
            return false;
        }

        if (digitsOnly) {
            if (node.isIntegralNumber()) {
                long v = node.longValue();
                return v > minOpen && v < maxOpen;
            }
            if (node.isNumber()) {
                return false;
            }
            if (node.isTextual()) {
                String s = node.asText().trim();
                if (!DIGITS_ONLY.matcher(s).matches()) {
                    return false;
                }
                try {
                    long v = Long.parseLong(s);
                    return v > minOpen && v < maxOpen;
                } catch (NumberFormatException e) {
                    return false;
                }
            }
            return false;
        }

        if (node.isNumber()) {
            double d = node.asDouble();
            return d > minOpen && d < maxOpen;
        }
        if (node.isTextual()) {
            try {
                double d = Double.parseDouble(node.asText().trim());
                return d > minOpen && d < maxOpen;
            } catch (NumberFormatException e) {
                return false;
            }
        }
        return false;
    }
}
