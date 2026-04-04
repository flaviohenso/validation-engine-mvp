# validation-engine-mvp

MVP do motor de validação dinâmica (Java 21, Spring Boot 3, PostgreSQL): regras persistidas, cinco executores de exemplo (três locais + dois HTTP para mock da bandeira) e APIs de validação e administração.

**Sugestão de regras com IA (Spring AI + Google Gemini):** módulo `com.flaviohenso.validation.ai` — endpoint `POST /api/v1/admin/rule-suggestions` (preview, sem persistir). Por padrão **desligado** (`validation.ai.enabled: false`); chave `GEMINI_API_KEY`. Documentação: **[docs/AI_ARCHITECTURE.md](docs/AI_ARCHITECTURE.md)**.

## Fluxo do engine (arquitetura e abstrações)

Esta seção descreve **como o pedido de validação percorre o código**, quais **abstrações** existem e **como uma linha no banco vira execução Java**.

### Visão em alto nível

1. O cliente chama `POST /api/v1/validate` com `flag`, `operation` e `payload` (JSON genérico).
2. O **`ValidationController`** delega ao **`ValidationService`**.
3. O serviço localiza no PostgreSQL o **`RuleSet`** ativo para aquele par (`flag`, `operation`), já carregado com a lista ordenada de **`RuleSetItem`** e, para cada item, a **`RuleDefinition`** correspondente.
4. Para cada definição, o serviço obtém um **`RuleExecutor`** pela chave `executor_key` (via **`RuleExecutorRegistry`**) e chama **`execute(rule, ctx)`**.
5. Cada executor devolve zero ou mais **`Violation`**; o serviço **acumula todas** (não interrompe na primeira falha) e monta a resposta com `traceId`, `valid` e `violations`.

```mermaid
flowchart LR
  API[ValidationController]
  VS[ValidationService]
  RS[RuleSetRepository]
  REG[RuleExecutorRegistry]
  EX[RuleExecutor implementações]
  API --> VS
  VS --> RS
  VS --> REG
  REG --> EX
```

---

### Persistência: tabelas ↔ objetos JPA

| Conceito de negócio | Tabela | Entidade JPA | Papel |
|---------------------|--------|--------------|--------|
| Definição de uma regra (catálogo) | `rule_definitions` | **`RuleDefinition`** | Uma linha = uma regra reutilizável: código estável, tipo, **qual executor** roda, **parâmetros JSON**, mensagem ao usuário. |
| Pacote aplicável a um contexto | `rule_sets` | **`RuleSet`** | Agrupa regras para um `flag` + `operation`, com `published_at` e `active`. O motor escolhe o pacote **ativo mais recentemente publicado**. |
| Ordem das regras dentro do pacote | `rule_set_items` | **`RuleSetItem`** | Liga um `RuleSet` a uma `RuleDefinition` com **`sort_order`** (ordem de execução). |

O Hibernate/JPA **mapeia colunas → campos**. O campo `params` usa **`JSONB`** no PostgreSQL e é mapeado para **`JsonNode`** (`@JdbcTypeCode(SqlTypes.JSON)`), ou seja: **o JSON da linha vira árvore Jackson em memória** sem um DTO fixo por regra.

O enum **`RuleType`** (`LOCAL` / `EXTERNAL`) classifica a regra semanticamente; **o dispatch não depende dele** — quem decide o comportamento é sempre o par **`executor_key` + `params`**.

---

### Mapeamento “regra no banco” → objeto em memória

1. **Flyway** cria o schema e pode popular dados (`V2__seed_mvp.sql`).
2. Em tempo de execução, o **`RuleSetRepository`** carrega um **`RuleSet`** com **`items`** e, em cada **`RuleSetItem`**, a **`RuleDefinition`** (fetch/`EntityGraph` conforme o repositório).
3. Cada **`RuleDefinition`** no heap contém:
   - **`code`**: identificador de negócio da regra (ex.: `RULE_FEE1_REQUIRED`), usado nas **`Violation`**.
   - **`executorKey`**: string que **nomeia o algoritmo** (ex.: `required`, `numeric_range`). Deve coincidir com **`RuleExecutor#key()`** de exatamente um bean Spring.
   - **`params`**: **`JsonNode`** — configuração **específica da instância** (qual campo validar, min/max, nomes de campos para API externa, etc.). Cada implementação de **`RuleExecutor`** **lê as chaves que espera** dentro desse JSON (ex.: `params.path("field").asText()`).
   - **`message`**: texto padrão quando a regra falha (copiado para **`Violation`** na maioria dos executores).

Ou seja: **não existe “um objeto Java por linha de regra”** no sentido de classes geradas; existe **uma única entidade `RuleDefinition`** e **várias classes `RuleExecutor`**, escolhidas por **`executor_key`**.

---

### Contrato de execução: `RuleExecutor`

```text
interface RuleExecutor {
    String key();   // deve ser único entre os beans @Component
    List<Violation> execute(RuleDefinition rule, ExecutionContext ctx);
}
```

- **`key()`**: liga a definição no banco ao código. O **`RuleExecutorRegistry`** injeta **todos** os `RuleExecutor` do contexto Spring e monta um **`Map<String, RuleExecutor>`** de `key()` → instância.
- **`execute(...)`**: recebe a **mesma** `RuleDefinition` (com `params` e `message`) e um **`ExecutionContext`** compartilhado entre todas as regras do pacote.

Se `executor_key` no banco **não** existir no mapa, o registry lança **`IllegalStateException`** (erro de configuração / deploy).

---

### Contexto compartilhado: `ExecutionContext`

Record imutável passado a todos os executores:

- **`payload`**: `JsonNode` — o JSON enviado pelo cliente em `validate.payload` (campos lidos por nome).
- **`traceId`**: UUID da requisição (correlação em logs e resposta).
- **`bandeiraClient`**: **`BandeiraClient`** — encapsula HTTP para a API da bandeira; só executores “externos” precisam dele.

Assim, regras locais e remotas **não precisam** de assinaturas diferentes: todas obedecem ao mesmo contrato.

---

### Resultado de uma regra: `Violation`

Record **`Violation(ruleCode, message)`**:

- **`ruleCode`**: normalmente o **`RuleDefinition.getCode()`** (código de negócio da regra).
- **`message`**: em geral a mensagem da definição; em falhas de integração pode incluir sufixo com detalhe técnico.

O serviço agrega **`List<Violation>`** até o fim do pacote e define **`valid = violations.isEmpty()`**.

---

### Onde a orquestração acontece: `ValidationService`

Responsabilidades:

1. Gerar **`traceId`**.
2. **`findFirstByFlagAndOperationAndActiveTrueOrderByPublishedAtDesc`** — resolve **um** pacote ativo (o mais novo).
3. Construir **`ExecutionContext`** uma vez.
4. Iterar **`ruleSet.getItems()`** na ordem JPA (`sort_order`).
5. Para cada item: `executorRegistry.get(def.getExecutorKey()).execute(def, ctx)` e **`addAll`** nas violações.
6. Log e retorno de **`ValidationResult`**.

Trecho conceitual do fluxo (sem colar o arquivo inteiro):

```text
para cada RuleSetItem ordenado:
    RuleDefinition def = item.getRuleDefinition()
    RuleExecutor ex = registry.get(def.getExecutorKey())
    violations += ex.execute(def, ctx)
```

---

### Executores concretos e uso de `params`

Cada linha abaixo é um **`@Component`** que implementa **`RuleExecutor`**. O **`executor_key`** na tabela deve ser **igual** a **`key()`**.

| `executor_key` | Classe | O que lê em `params` | O que faz |
|----------------|--------|----------------------|-----------|
| `required` | `RequiredExecutor` | `field` — nome do campo no `payload` | Falha se o campo for ausente, `null` ou string em branco. |
| `numeric_range` | `NumericRangeExecutor` | `field`, `min`, `max` | Falha se não for número ou estiver fora do intervalo. |
| `conditional_installment` | `ConditionalInstallmentExecutor` | Campos base + opcionais: `installmentProductEquals`, `validateInstallmentCountAndFee2`, `additionalParcelField`, `additionalParcelMinOpen`/`MaxOpen`, `additionalParcelDigitsOnly` | Modo legado: sufixo **ou** `installmentCount` preenchido → parcelas ≥ 2 e `fee2`. Modo estendido: ex. produto exato `CREDIT_INSTALLMENTS` + `AdcParc` obrigatório, estritamente entre 0 e 100, só dígitos se texto (ver JavaDoc e `V3__rule_credit_installments_adcparc.sql`). |
| `http_merchant_active` | `HttpMerchantActiveExecutor` | `merchantIdField` | Lê o merchant no payload, chama **`BandeiraClient.getMerchantStatus`**, falha se inativo ou erro de integração. |
| `http_product_enrolled` | `HttpProductEnrolledExecutor` | `merchantIdField`, `productCodeField` | Chama **`getProductEnrollment`**, falha se não matriculado ou erro de integração. |

**Nova combinação de regra sem deploy:** só é possível enquanto **`executor_key`** já existir e **`params`** forem compatíveis com o que o executor lê. **Novo tipo de validação** (novo algoritmo) exige **nova classe `RuleExecutor`** + novo bean registrado pelo Spring (e migração ou insert com o novo `executor_key`).

---

### Integração externa: `BandeiraClient`, `RestBandeiraClient` e `RestClient`

- Interface **`BandeiraClient`**: contrato usado pelo **`ExecutionContext`** e pelos executores HTTP.
- **`RestBandeiraClient`** (perfil **sem** `mock-bandeira`): usa **`RestClient`** (`bandeira.base-url`, timeouts em **`application.yml`**; bean em **`AppConfig`**).
- **`MockBandeiraClient`** (perfil **`mock-bandeira`**): respostas fixas em processo, sem rede.
- Erros HTTP/rede na implementação REST viram **`BandeiraIntegrationException`**; os executores capturam e geram **`Violation`**.

---

### API HTTP (entrada do fluxo)

- **`ValidationController`**: valida o body com Bean Validation (`@Valid` em **`ValidateRequest`**) e chama **`ValidationService.validate`**.
- **`GlobalExceptionHandler`**: por exemplo **`RuleSetNotFoundException`** → 404; erros de validação do request → 400.

---

### Resumo

| Abstração | Função |
|-----------|--------|
| **`RuleDefinition`** | Linha do catálogo: `code`, `executor_key`, `params` (JSON), `message`. |
| **`RuleSet` / `RuleSetItem`** | Pacote versionado por contexto (`flag` + `operation`) e **ordem** das regras. |
| **`RuleExecutor`** | Algoritmo plugável; identificado por **`key()`** = **`executor_key`**. |
| **`RuleExecutorRegistry`** | Mapa Spring `executor_key` → implementação. |
| **`ExecutionContext`** | `payload` + `traceId` + cliente HTTP da bandeira. |
| **`Violation`** | Uma falha atômica (`ruleCode` + `message`). |
| **`ValidationService`** | Orquestra leitura do pacote e execução sequencial com acúmulo de violações. |

## Pré-requisitos

- Java 21
- Maven 3.9+
- Docker (para Postgres + WireMock)

## Subir infraestrutura

```bash
docker compose up -d
```

- Postgres: `localhost:5432`, banco `validation`, usuário/senha `validation`.
- WireMock (mock bandeira): `localhost:9090`.

## Executar a aplicação

```bash
mvn spring-boot:run
```

A aplicação usa `application.yml` (Postgres e bandeira em `localhost`). Para rodar a app dentro do Docker na mesma rede do compose, use o perfil `docker` e variável `SPRING_PROFILES_ACTIVE=docker` (veja `application-docker.yml`).

### Integração “bandeira”: HTTP real, WireMock ou mock em memória

O código **não inventa** respostas sozinho no modo padrão: **`RestBandeiraClient`** faz **HTTP real** para `bandeira.base-url` (`GET /merchants/{id}/status`, etc.).

- **WireMock (recomendado com `docker compose`)**: sobe o serviço na porta **9090**; a app aponta para `http://localhost:9090` e as respostas vêm dos JSON em `wiremock/mappings/`. Ou seja: é **mock externo** via rede, não um `if` dentro da aplicação.
- **API real da bandeira**: basta alterar `bandeira.base-url` para a URL oficial (credenciais/TLS conforme o contrato).
- **Mock em memória (sem subir WireMock)**: perfil Spring **`mock-bandeira`** → bean **`MockBandeiraClient`**, sem `RestClient` e sem chamada HTTP. Comportamento alinhado aos stubs do WireMock (`MCH-INACTIVE`, `NOT_ENROLLED`, etc.).

```bash
SPRING_PROFILES_ACTIVE=mock-bandeira mvn spring-boot:run
```

## Endpoints principais

### Validar payload

`POST /api/v1/validate`

```json
{
  "flag": "VISA",
  "operation": "UPDATE_FEE",
  "payload": {
    "merchantId": "MCH-778899",
    "productCode": "CREDIT_CLASSIC",
    "fee1": 2.35,
    "fee2": null,
    "installmentCount": null,
    "effectiveFrom": "2026-05-01",
    "currency": "BRL"
  }
}
```

Resposta: `traceId`, `valid`, `violations[]` com `ruleCode` e `message`.

### Admin (precificação / operação)

- `GET /api/v1/admin/rule-definitions` — listar definições
- `POST /api/v1/admin/rule-definitions` — criar definição
- `PUT /api/v1/admin/rule-definitions/{id}` — atualizar parâmetros (código imutável pelo id)
- `GET /api/v1/admin/rule-sets` — listar pacotes
- `POST /api/v1/admin/rule-sets` — criar pacote (ordem das regras = ordem da lista)
- `POST /api/v1/admin/rule-sets/{id}/publish` — publicar (desativa outro pacote ativo para o mesmo flag + operation)
- `POST /api/v1/admin/rule-suggestions` — texto natural → rascunho `AiRuleDraftDto` + `validationErrors` (Spring AI + Google Gemini; ver [docs/AI_ARCHITECTURE.md](docs/AI_ARCHITECTURE.md))

## Dados iniciais

Flyway `V2__seed_mvp.sql` cria as cinco regras e o pacote `VISA` / `UPDATE_FEE`.

## Cenários de teste com WireMock

- `merchantId` `MCH-INACTIVE` → status inativo no mock.
- `productCode` `NOT_ENROLLED` (com `MCH-778899`) → `enrolledForPricing: false`.

## Build e testes

```bash
mvn test
mvn package
```
