package com.flaviohenso.validation.ai.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.flaviohenso.validation.ai.catalog.ExecutorCatalog;
import com.flaviohenso.validation.ai.config.AiSuggestionProperties;
import com.flaviohenso.validation.ai.dto.AiRuleDraftDto;
import com.flaviohenso.validation.ai.dto.RuleSuggestionRequest;
import com.flaviohenso.validation.ai.dto.RuleSuggestionResponse;
import com.flaviohenso.validation.ai.exception.RuleSuggestionException;
import com.flaviohenso.validation.ai.support.ModelJsonExtractor;
import com.flaviohenso.validation.ai.validation.RuleDraftValidator;
import java.util.ArrayList;
import java.util.List;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.stereotype.Service;

/**
 * Orquestra a chamada ao {@link ChatClient} (Spring AI) e a validação do rascunho.
 *
 * <p>O Spring AI 1.1.x expõe {@link ChatClient.Builder} como bean (não {@link ChatClient} directamente);
 * este serviço faz {@code build()} por pedido.
 *
 * <p>Se não houver builder (ex.: {@code ChatModel} / Gemini não configurados), trata como recurso
 * indisponível na resposta (sem exceção), alinhado a {@link AiSuggestionProperties#enabled()}.
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class RuleSuggestionService {

    private final ObjectProvider<ChatClient.Builder> chatClientBuilderProvider;
    private final AiSuggestionProperties aiProperties;
    private final RuleDraftValidator draftValidator;
    private final ObjectMapper objectMapper;

    public RuleSuggestionResponse suggest(RuleSuggestionRequest request) {
        if (!aiProperties.enabled()) {
            return RuleSuggestionResponse.disabled(
                    "Sugestão por IA desligada (validation.ai.enabled=false). Ative o perfil `ai` e configure GEMINI_API_KEY — ver docs/AI_ARCHITECTURE.md.");
        }
        ChatClient.Builder builder = chatClientBuilderProvider.getIfAvailable();
        if (builder == null) {
            return RuleSuggestionResponse.disabled(
                    "Spring AI sem ChatClient.Builder (normalmente falta ChatModel Gemini): confirme "
                            + "spring.ai.model.chat=google-genai, spring.ai.google.genai.api-key e o perfil `ai`.");
        }

        ChatClient client = builder.build();

        String system = buildSystemPrompt();
        String user = buildUserPrompt(request);

        String raw;
        try {
            raw = client.prompt().system(system).user(user).call().content();
        } catch (Exception e) {
            log.warn("Falha na chamada ao modelo (Spring AI)", e);
            throw new RuleSuggestionException("Falha ao chamar o modelo: " + e.getMessage(), e);
        }

        List<AiRuleDraftDto> drafts;
        try {
            drafts = ModelJsonExtractor.parseDrafts(objectMapper, raw);
        } catch (Exception e) {
            log.warn("Resposta do modelo não é JSON parseável: {}", raw);
            throw new RuleSuggestionException(
                    "O modelo não retornou JSON no formato esperado. Ajuste o prompt ou tente novamente. Detalhe: "
                            + e.getMessage(),
                    e);
        }

        List<String> validationErrors = new ArrayList<>();
        for (int i = 0; i < drafts.size(); i++) {
            String prefix = drafts.size() == 1 ? "" : "[" + (i + 1) + "] ";
            for (String err : draftValidator.validate(drafts.get(i))) {
                validationErrors.add(prefix + err);
            }
        }

        AiRuleDraftDto draft = drafts.getFirst();
        return new RuleSuggestionResponse(true, null, draft, drafts, validationErrors, raw);
    }

    private String buildSystemPrompt() {
        return """
                Você é um assistente que traduz regras de negócio em português para configuração JSON \
                do motor de validação.\
                
                """
                + ExecutorCatalog.toPromptSection();
    }

    private String buildUserPrompt(RuleSuggestionRequest request) {
        StringBuilder u = new StringBuilder();
        u.append("Descrição da regra em linguagem natural:\n").append(request.naturalLanguage()).append("\n");
        if (request.flagHint() != null && !request.flagHint().isBlank()) {
            u.append("\nContexto bandeira (flag): ").append(request.flagHint());
        }
        if (request.operationHint() != null && !request.operationHint().isBlank()) {
            u.append("\nContexto operação: ").append(request.operationHint());
        }
        if (request.payloadSampleJson() != null && !request.payloadSampleJson().isBlank()) {
            u.append("\nExemplo de payload JSON (referência de nomes de campos):\n")
                    .append(request.payloadSampleJson());
        }
        u.append("\n\nLembrete: responda somente com o JSON no formato especificado, sem texto extra.");
        return u.toString();
    }
}
