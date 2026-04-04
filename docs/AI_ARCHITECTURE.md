# Arquitetura — Spring AI e sugestão de regras (Google Gemini)

Este documento descreve **como a integração com LLM (Spring AI + Google GenAI / Gemini)** se encaixa no **validation-engine-mvp**, **sem** alterar o fluxo síncrono de `POST /api/v1/validate`.

---

## 1. Princípios

| Princípio | Detalhe |
|-----------|---------|
| **Separação tempo de design vs. runtime** | A LLM participa só da **criação/edição assistida** de regras. O motor em execução **só lê** `rule_definitions` no PostgreSQL. |
| **Nada de LLM no hot path** | `ValidationService` e `RuleExecutor` **nunca** chamam `ChatClient`. |
| **Catálogo fechado** | O modelo só pode sugerir `executorKey` presentes em `ExecutorCatalog` (espelho dos executores Java). |
| **Validação obrigatória no servidor** | `RuleDraftValidator` rejeita rascunhos inválidos **antes** de qualquer persistência futura. |
| **Endpoint atual = preview** | `POST /api/v1/admin/rule-suggestions` **não grava** no banco; retorna JSON para revisão humana. |

---

## 2. Visão de componentes

```text
┌─────────────────────────────────────────────────────────────────┐
│  RuleSuggestionController  (POST .../admin/rule-suggestions)       │
└───────────────────────────────┬─────────────────────────────────┘
                                │
                                ▼
┌─────────────────────────────────────────────────────────────────┐
│  RuleSuggestionService                                           │
│    • Checa validation.ai.enabled + existência de ChatClient      │
│    • Monta system prompt (ExecutorCatalog.toPromptSection())     │
│    • ChatClient.prompt().system().user().call().content()        │
│    • ModelJsonExtractor.parse → AiRuleDraftDto                   │
└───────────────────────────────┬─────────────────────────────────┘
                                │
                                ▼
┌─────────────────────────────────────────────────────────────────┐
│  RuleDraftValidator → List<String> validationErrors              │
└─────────────────────────────────────────────────────────────────┘
                                │
                                ▼
                    RuleSuggestionResponse (HTTP 200)
```

**Dependências Spring AI**

- `spring-ai-bom` **1.1.4** (a linha 1.0.0 do BOM **não** publica o starter Google GenAI no Maven Central).
- `spring-ai-starter-model-google-genai` — cliente **Gemini** (Gemini Developer API com API key ou Vertex AI).

**Propriedades Spring AI (Gemini Developer API)**

| Propriedade | Função |
|-------------|--------|
| `spring.ai.model.chat` | `google-genai` (padrão ao usar o starter). |
| `spring.ai.google.genai.api-key` | Chave do [Google AI Studio](https://aistudio.google.com/app/apikey). |
| `spring.ai.google.genai.chat.options.model` | Id do modelo (padrão: `gemini-2.5-flash`). Sobrescreva com `GEMINI_MODEL`. |
| `spring.ai.google.genai.chat.options.response-mime-type` | `application/json` — favorece resposta JSON para o parser. |

**Configuração própria da aplicação**

- `validation.ai.enabled` — liga/desliga o fluxo que **chama** a LLM (padrão `false` em `application.yml`).

---

## 3. Pacotes Java (`com.flaviohenso.validation.ai`)

| Pacote / classe | Responsabilidade |
|-----------------|------------------|
| `catalog.ExecutorCatalog` | Texto para o **system prompt** + `Set` de `executorKey` permitidos. |
| `config.AiModuleConfiguration` | `@EnableConfigurationProperties` para o módulo. |
| `config.AiSuggestionProperties` | `validation.ai.*`. |
| `dto.RuleSuggestionRequest` | Entrada HTTP (`naturalLanguage`, hints opcionais). |
| `dto.AiRuleDraftDto` | Formato esperado do JSON devolvido pelo modelo. |
| `dto.RuleSuggestionResponse` | `featureEnabled`, `draft` (1.º rascunho), `drafts` (lista), `validationErrors`, `rawModelContent`. |
| `service.RuleSuggestionService` | Orquestração ChatClient + parse + validador. |
| `support.ModelJsonExtractor` | Remove cercas ```json do texto, se houver. |
| `validation.RuleDraftValidator` | Regras determinísticas sobre o draft. |
| `web.RuleSuggestionController` | REST. |
| `exception.RuleSuggestionException` | Falha de rede/parse; mapeada para **502** em `GlobalExceptionHandler`. |

---

## 4. Configuração

### 4.1 Padrão (sem chamar LLM)

`application.yml`:

- `validation.ai.enabled: false` — o endpoint responde **200** com `featureEnabled: false` e mensagem explicativa.
- `spring.ai.google.genai.api-key: ${GEMINI_API_KEY:}` — pode ficar vazio; com `enabled: false` não há chamada.

### 4.2 Habilitar sugestão (Gemini)

1. Obtenha uma API key no **Google AI Studio**: [aistudio.google.com/app/apikey](https://aistudio.google.com/app/apikey).
2. Exporte: `export GEMINI_API_KEY=...`
3. (Opcional) Modelo: `export GEMINI_MODEL=gemini-2.5-flash` — o padrão no YAML já aponta para `gemini-2.5-flash`; confira o **id exato** na [documentação de modelos](https://ai.google.dev/gemini-api/docs/models).
4. Ative o perfil `ai` **ou** defina `validation.ai.enabled: true`.

Exemplo:

```bash
export GEMINI_API_KEY=...
export SPRING_PROFILES_ACTIVE=ai
mvn spring-boot:run
```

O arquivo `application-ai.yml` define `validation.ai.enabled: true` quando o perfil `ai` está ativo.

### 4.3 Vertex AI (produção Google Cloud)

Alternativa à API key: configure `project-id`, `location` e credenciais conforme [Spring AI — Google GenAI](https://docs.spring.io/spring-ai/reference/api/chat/google-genai-chat.html) (sem `api-key`).

---

## 5. Contrato HTTP

**`POST /api/v1/admin/rule-suggestions`**

Request (exemplo):

```json
{
  "naturalLanguage": "A taxa fee1 não pode ficar vazia.",
  "flagHint": "VISA",
  "operationHint": "UPDATE_FEE",
  "payloadSampleJson": "{\"fee1\": 1.2, \"merchantId\": \"MCH-1\"}"
}
```

Response (exemplo — recurso desligado):

```json
{
  "featureEnabled": false,
  "featureDisabledReason": "Sugestão por IA desligada ...",
  "draft": null,
  "validationErrors": [],
  "rawModelContent": null
}
```

Response (recurso ligado — rascunho com erros de validação):

```json
{
  "featureEnabled": true,
  "featureDisabledReason": null,
  "draft": { "executorKey": "required", "params": { "field": "fee1" }, "message": "..." },
  "validationErrors": [],
  "rawModelContent": "..."
}
```

Erros da **LLM** (rede, JSON ilegível): **502** com `{ "error": "..." }`.

---

## 6. Próximos passos (não implementados neste MVP)

- Botão “Aplicar rascunho” → `POST /api/v1/admin/rule-definitions` com corpo derivado de `AiRuleDraftDto`.
- JSON Schema por executor (validação mais rica que o switch atual).
- RAG sobre documentação interna (`VectorStore` Spring AI).

---

## 7. Segurança e LGPD

- Chave **somente no servidor**; nunca no browser.
- Evitar enviar dados pessoais reais em `naturalLanguage` / `payloadSampleJson`; usar exemplos anonimizados.
- Revisar política de retenção de logs (`rawModelContent`).

---

## 8. Referências

- [Spring AI](https://docs.spring.io/spring-ai/reference/)
- [Spring AI — Google GenAI Chat](https://docs.spring.io/spring-ai/reference/api/chat/google-genai-chat.html)
- [Gemini API](https://ai.google.dev/gemini-api/docs)
