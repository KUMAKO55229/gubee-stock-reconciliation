# Gubee Stock Reconciliation

Serviço de reconciliação de estoque para integração com marketplaces.

## Tecnologias

- Java 21 + Spring Boot 3.2
- PostgreSQL 16 + Flyway
- Kafka (opcional, desabilitado por padrão)
- Testcontainers
- OpenAPI/Swagger
- Micrometer/Prometheus
- Arquitetura hexagonal (ports & adapters)

## Pré-requisitos

- Docker e Docker Compose
- Java 21

## Como rodar

### Somente o banco (desenvolvimento)

```bash
docker compose up postgres -d
./mvnw spring-boot:run
```

### Aplicação e banco no Docker

Entre na pasta do projeto (onde está o `docker-compose.yml`):

```bash
cd gubee-stock-reconciliation
docker compose --profile full up --build -d
```

A imagem compila o JAR dentro do Docker (não precisa rodar `./mvnw package` antes).

API Key no profile `full` (use no header `X-API-Key`, **não** como comando no terminal): `prod-key-change-me`

### Verificar saúde

```bash
curl http://localhost:8080/actuator/health
```

### Logs em JSON

```bash
SPRING_PROFILES_ACTIVE=json ./mvnw spring-boot:run
```

## Endpoints

| Método | Endpoint | Auth | Descrição |
|--------|----------|------|-----------|
| POST | `/events` | Sim | Processa evento de estoque/pedido |
| GET | `/events?status=PENDING` | Sim | Lista eventos por status |
| GET | `/inconsistencies` | Sim | Eventos INCONSISTENT |
| GET | `/events/inconsistencies` | Sim | Mesma listagem de INCONSISTENT |
| GET | `/stocks/{accountId}/{sku}` | Sim | Saldo atual |
| GET | `/stocks/{accountId}/{sku}/history` | Sim | Histórico de alterações |
| GET | `/actuator/health` | Não | Health check |
| GET | `/actuator/prometheus` | Não | Métricas |
| GET | `/swagger-ui.html` | Não | Documentação da API |

Header de autenticação: `X-API-Key` (dev: `dev-key-1` ou `dev-key-2`)

## Exemplos de requisição

### STOCK_ADJUSTED

```bash
curl -s -X POST http://localhost:8080/events \
  -H "Content-Type: application/json" \
  -H "X-API-Key: dev-key-1" \
  -d '{
    "eventId": "adj-001",
    "type": "STOCK_ADJUSTED",
    "occurredAt": "2026-05-30T10:00:00Z",
    "accountId": "account-001",
    "sku": "ABC-123",
    "available": 10,
    "reason": "manual_adjustment"
  }'
```

### ORDER_CREATED

```bash
curl -s -X POST http://localhost:8080/events \
  -H "Content-Type: application/json" \
  -H "X-API-Key: dev-key-1" \
  -d '{
    "eventId": "ord-001",
    "type": "ORDER_CREATED",
    "occurredAt": "2026-05-30T10:00:00Z",
    "marketplace": "MERCADO_LIVRE",
    "accountId": "account-001",
    "externalOrderId": "ML-123456",
    "sku": "ABC-123",
    "quantity": 2
  }'
```

### ORDER_CANCELLED

```bash
curl -s -X POST http://localhost:8080/events \
  -H "Content-Type: application/json" \
  -H "X-API-Key: dev-key-1" \
  -d '{
    "eventId": "can-001",
    "type": "ORDER_CANCELLED",
    "occurredAt": "2026-05-30T10:05:00Z",
    "marketplace": "MERCADO_LIVRE",
    "accountId": "account-001",
    "externalOrderId": "ML-123456",
    "sku": "ABC-123",
    "quantity": 2
  }'
```

### STOCK_SYNC_SENT

```bash
curl -s -X POST http://localhost:8080/events \
  -H "Content-Type: application/json" \
  -H "X-API-Key: dev-key-1" \
  -d '{
    "eventId": "sync-001",
    "type": "STOCK_SYNC_SENT",
    "occurredAt": "2026-05-30T10:15:00Z",
    "marketplace": "MERCADO_LIVRE",
    "accountId": "account-001",
    "sku": "ABC-123",
    "quantitySent": 8
  }'
```

### MARKETPLACE_STOCK_RESTORED

```bash
curl -s -X POST http://localhost:8080/events \
  -H "Content-Type: application/json" \
  -H "X-API-Key: dev-key-1" \
  -d '{
    "eventId": "rest-001",
    "type": "MARKETPLACE_STOCK_RESTORED",
    "occurredAt": "2026-05-30T10:20:00Z",
    "marketplace": "MERCADO_LIVRE",
    "accountId": "account-001",
    "externalOrderId": "ML-123456",
    "sku": "ABC-123",
    "quantity": 2
  }'
```

### Consultas

```bash
curl -s http://localhost:8080/stocks/account-001/ABC-123 -H "X-API-Key: dev-key-1"
curl -s http://localhost:8080/stocks/account-001/ABC-123/history -H "X-API-Key: dev-key-1"
curl -s "http://localhost:8080/events?status=PENDING" -H "X-API-Key: dev-key-1"
curl -s http://localhost:8080/inconsistencies -H "X-API-Key: dev-key-1"
```

## Postman

Importe os dois arquivos da pasta `postman/`:

1. `gubee-stock-reconciliation.postman_collection.json`
2. `gubee-stock-reconciliation-dev-local.postman_environment.json`

No Postman, selecione o ambiente **Gubee Stock - Dev Local** (canto superior direito). Sem ambiente, a coleção usa `dev-key-1` por padrão.

| Variável | Valor local (`./mvnw spring-boot:run`) | Docker `--profile full` |
|----------|----------------------------------------|-------------------------|
| `apiKey` | `dev-key-1` | `prod-key-change-me` (ambiente `Gubee Stock - Docker`) |
| `accountId` | `apresentacao` | idem |
| `sku` | `PROD-DEMO` | idem |

Estrutura da coleção:

- **A** — ambiente (health, sanidade)
- **B** — fluxos B-1 a B-7 do desafio (+ reset de estoque)
- **C** — segurança (401, 403, endpoint público)
- **D** — consultas (saldo, histórico, PENDING, inconsistências)

Conferir dados no banco após cada passo:

```bash
docker exec -it gubee-stock-postgres psql -U stockuser -d stockdb
```

### `Invalid API key` no Postman

| Causa | O que fazer |
|-------|-------------|
| Ambiente errado ou `apiKey` vazio | Selecione **Gubee Stock - Dev Local** ou confira em *Environments* → `apiKey` = `dev-key-1` |
| App no Docker (`docker compose --profile full`) | Use o ambiente **Gubee Stock - Docker** (`prod-key-change-me`) |
| Variável não resolvida | No Postman, aba *Headers*: o valor não pode ser literal `{{apiKey}}` |
| Teste manual | `curl -s http://localhost:8080/stocks/apresentacao/PROD-DEMO -H "X-API-Key: dev-key-1"` → deve retornar JSON (não erro) |

Reimporte a coleção se você importou uma versão antiga (agora há script que injeta o header automaticamente).

## Cenários cobertos por testes

| # | Cenário | Teste |
|---|---------|-------|
| 1 | Ajuste inicial | `stockAdjusted_setsAbsoluteBalance` |
| 2 | Pedido baixa estoque | `orderCreated_decrementsStock` |
| 3 | Cancelamento devolve estoque | `orderCancelled_restoresStock` |
| 4 | Duplicata por eventId | `duplicateEventId_isIgnored` |
| 5 | Cancelamento duplicado | `duplicateCancellation_isIgnored` |
| 6 | Cancelamento antes do pedido | `cancellationBeforeOrder_*` |
| 7 | Concorrência no mesmo SKU | `concurrentOrders_sameSku_neverGoesNegative` |
| 8 | Recomposição marketplace | `marketplaceRestored_thenOrderCancelled_*` |

## Como rodar os testes

```bash
./mvnw test
./mvnw test jacoco:report
```

Relatório JaCoCo: `target/site/jacoco/index.html`

## Status dos eventos

| Status | HTTP | Significado |
|--------|------|-------------|
| PROCESSED | 200 | Aplicado com sucesso |
| IGNORED | 200 | Duplicata, sem alterar saldo |
| PENDING | 202 | Fora de ordem, aguardando par |
| INCONSISTENT | 422 | Estoque insuficiente, saldo em 0 |

## Problemas comuns

### `no configuration file provided: not found`

Você rodou `docker compose` fora da pasta do projeto. O `docker-compose.yml` fica em `gubee-stock-reconciliation/`:

```bash
cd gubee-stock-reconciliation
docker compose --profile full up --build -d
```

`prod-key-change-me` é a **API Key** (header `X-API-Key` no Postman/curl), não um comando de terminal.

### Flyway: `Migration checksum mismatch`

O Postgres em Docker guarda o histórico das migrations. Se o arquivo `V1__create_schema.sql` mudou depois da primeira execução, o Flyway bloqueia a subida.

**Solução em desenvolvimento** (apaga dados locais do banco):

```bash
docker compose down -v
docker compose up postgres -d
./mvnw spring-boot:run
```

Se precisar manter os dados e só alinhar o checksum, use `flyway repair` com a mesma URL do `application.yml`.

## Limitações conhecidas

- API Key estática, sem rotação automática.
- Sem paginação em histórico e listagem de eventos.
- Kafka desabilitado por padrão (`STOCK_KAFKA_ENABLED=true` para habilitar).
- Reprocessamento de PENDING a cada 60s (`STOCK_PENDING_REPROCESSOR_INTERVAL_MS`).
- Mensagens Kafka em JSON, sem schema registry.

## Arquitetura

```
REST / Kafka
    -> adapters de entrada
    -> StockReconciliationService
    -> adapters de persistência
    -> PostgreSQL
```
