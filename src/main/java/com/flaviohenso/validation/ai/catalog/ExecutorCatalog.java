package com.flaviohenso.validation.ai.catalog;

import java.util.Arrays;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * Catálogo <strong>fechado</strong> de executores que o motor conhece. Usado em dois pontos:
 *
 * <ul>
 *   <li><strong>Prompt para a LLM</strong> — texto embutido em {@link #toPromptSection()} para o
 *       modelo só sugerir {@code executorKey} e {@code params} compatíveis.
 *   <li><strong>Validação server-side</strong> — conjunto {@link #knownExecutorKeys()} para rejeitar
 *       chaves inventadas.
 * </ul>
 */
public final class ExecutorCatalog {

    private ExecutorCatalog() {}

    private static final ExecutorDoc[] DOCS = {
            new ExecutorDoc(
                    "required",
                    "Campo obrigatório (não nulo / string não vazia).",
                    """
                    params: { "field": "<nome do campo no payload>" }\
                    """),
            new ExecutorDoc(
                    "numeric_range",
                    "Número dentro de intervalo fechado [min, max].",
                    """
                    params: { "field": "...", "min": <número>, "max": <número> }\
                    """),
            new ExecutorDoc(
                    "conditional_installment",
                    "Regras condicionais de parcelamento / AdcParc (ver JavaDoc do executor).",
                    """
                    params: ver README; exemplos: sufixo CREDIT_INSTALLMENT, additionalParcelField,\
                     validateInstallmentCountAndFee2, etc.\
                    """),
            new ExecutorDoc(
                    "http_merchant_active",
                    "Consulta HTTP: estabelecimento ativo na bandeira.",
                    """
                    params: { "merchantIdField": "merchantId" }\
                    """),
            new ExecutorDoc(
                    "http_product_enrolled",
                    "Consulta HTTP: produto matriculado para precificação.",
                    """
                    params: { "merchantIdField": "merchantId", "productCodeField": "productCode" }\
                    """)
    };

    public static Set<String> knownExecutorKeys() {
        return Arrays.stream(DOCS).map(ExecutorDoc::key).collect(Collectors.toUnmodifiableSet());
    }

    /**
     * Bloco de texto incluído no system prompt da LLM.
     */
    public static String toPromptSection() {
        StringBuilder sb = new StringBuilder();
        sb.append("Executores permitidos (executorKey deve ser exatamente um destes valores):\n\n");
        for (ExecutorDoc d : DOCS) {
            sb.append("- ")
                    .append(d.key())
                    .append(": ")
                    .append(d.description())
                    .append("\n  ")
                    .append(d.paramsHint().trim())
                    .append("\n\n");
        }
        sb.append(
                """
                Responda APENAS com JSON válido (sem markdown): um único objeto OU um array de objetos, \
                cada um no formato:
                {
                  "suggestedCode": "RULE_OPCIONAL_EM_MAIUSCULAS",
                  "executorKey": "<um dos valores acima>",
                  "params": { ... },
                  "message": "<mensagem de violação em português>",
                  "needsClarification": false,
                  "clarificationNotes": null
                }
                Use array quando a descrição natural implicar várias regras distintas (ex.: obrigatoriedade \
                de um campo e outra regra condicional).\
                Se faltar informação essencial, use needsClarification true e explique em clarificationNotes,\
                 e preencha executorKey com o melhor palpite ou string vazia se impossível.\
                """);
        return sb.toString();
    }

    private record ExecutorDoc(String key, String description, String paramsHint) {}
}
