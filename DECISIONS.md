# DECISIONS.md — Gubee Stock Reconciliation

## 1. Interpretação do problema

O serviço consolida eventos de pedidos, cancelamentos, ajustes manuais, sincronismos e recomposições de marketplace em um saldo único por conta e SKU, com histórico auditável. Os riscos principais são: duplicidade de eventos, cancelamentos repetidos, eventos fora de ordem e concorrência no mesmo produto.

---

## 2. Fonte da verdade do estoque

A tabela `stock_balance` é a fonte da verdade. A chave é **`(accountId, sku)`**, não `(marketplace, accountId, sku)`.

O estoque físico do seller é único: o mesmo SKU anunciado em vários marketplaces consome o mesmo depósito. Saldos separados por canal aumentariam o risco de overselling.

O marketplace aparece em `stock_history` para rastreio, mas não entra na chave do saldo.

### 2.1 Isolamento entre contas

`account-001/ABC-123` e `account-002/ABC-123` são registros independentes. Toda leitura e escrita de saldo, histórico e rastreio de pedido usa `accountId` na chave de busca.

---

## 3. Idempotência

Duas camadas:

1. **Banco:** `event_id` em `stock_event` com `UNIQUE`.
2. **Aplicação:** consulta por `eventId` antes de processar; se já existe, retorna `IGNORED` sem alterar saldo.

---

## 4. Duplicidade lógica

Dois cancelamentos do mesmo pedido (`externalOrderId` igual, `eventId` diferente) não podem restaurar estoque duas vezes. A tabela `order_tracking` guarda `stock_restored`:

- Após o primeiro cancelamento ou recomposição válida, `stock_restored = true`.
- Novos cancelamentos ou `MARKETPLACE_STOCK_RESTORED` para o mesmo pedido retornam `IGNORED`.

---

## 5. Eventos fora de ordem

Comportamento: **PENDING** com compensação quando o par chega.

Quando `ORDER_CANCELLED` chega antes de `ORDER_CREATED`:

1. O evento fica `PENDING` (HTTP 202).
2. É criado um registro em `order_tracking` com `status=CANCELLED` e `stock_restored=true` (cancelamento antecipado).
3. Quando `ORDER_CREATED` chega, o serviço detecta esse registro e não altera o saldo (efeito líquido zero).
4. O evento `PENDING` correspondente passa para `PROCESSED` na mesma transação.
5. O `PendingEventReprocessorJob` (60s) encerra pendências que já foram compensadas, como fallback.

---

## 6. Concorrência

**Lock pessimista** (`SELECT FOR UPDATE`) em `stock_balance` via JPA.

Dois pedidos simultâneos no mesmo SKU são serializados no banco. O método `decrement()` aplica piso em zero: o saldo não fica negativo. Pedidos acima do disponível geram `INCONSISTENT` (HTTP 422).

---

## 7. Comportamento com múltiplas instâncias

Seguro para várias réplicas porque:

1. Idempotência garantida pelo `UNIQUE` em `event_id`.
2. Lock pessimista no PostgreSQL por `(accountId, sku)`.
3. Sem estado em memória; decisões vêm do banco.

Limitação: throughput menor em SKUs muito disputados. Em produção, particionaria Kafka por `accountId+sku`.

---

## 8. Estoque insuficiente

Quando `ORDER_CREATED` excede o saldo:

1. O evento é aceito (não retorna 400).
2. Saldo vai para 0.
3. Status `INCONSISTENT` (HTTP 422).
4. Pedido registrado em `order_tracking` para cancelamentos futuros.

Consulta em `GET /inconsistencies` ou `GET /events/inconsistencies`.

---

## 9. Trade-offs assumidos

| Decisão | Escolha | Trade-off |
|---------|---------|-----------|
| Banco | PostgreSQL | ACID e constraints; menos flexível que document store |
| Entrada | REST + Kafka opcional | Kafka off por padrão para simplificar execução local |
| Lock | Pessimista | Mais seguro, menos throughput em pico |
| Fora de ordem | PENDING + compensação | Consistência eventual controlada |
| Estoque baixo | Piso 0 + INCONSISTENT | Aceita evento e sinaliza triagem |
| Chave | (accountId, sku) | Evita overselling entre canais |

---

## 10. Simplificações por causa do prazo

- API Key estática.
- Kafka sem schema registry.
- Reprocessador de PENDING simples (sem dead-letter com backoff).
- Sem paginação nas consultas.

---

## 11. O que faria diferente em produção

- Schema registry (Confluent) para Kafka.
- Outbox pattern para publicação após commit.
- OpenTelemetry para tracing.
- Alertas em eventos INCONSISTENT via Prometheus AlertManager.
- Paginação nas APIs de consulta.
- Partition key `accountId+sku` no Kafka.
- Rotação de API Keys via Vault ou Secrets Manager.

---

## 12. Tecnologias e justificativas

| Tecnologia | Motivo |
|------------|--------|
| Java 21 | LTS, bom suporte a concorrência |
| Spring Boot 3.2 | Ecossistema maduro, Actuator |
| PostgreSQL 16 | ACID, `FOR UPDATE`, constraints |
| Flyway | Schema versionado |
| Testcontainers | Testes contra banco real |
| Micrometer/Prometheus | Métricas operacionais |
| OpenAPI | Contrato e documentação da API |
| Hexagonal | Domínio isolado de infraestrutura |
