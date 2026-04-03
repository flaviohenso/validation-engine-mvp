# validation-engine-mvp

MVP do motor de validação dinâmica (Java 21, Spring Boot 3, PostgreSQL): regras persistidas, cinco executores de exemplo (três locais + dois HTTP para mock da bandeira) e APIs de validação e administração.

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
