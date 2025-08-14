# Wallet Service

![GitHub tag](https://img.shields.io/github/v/tag/douglasppa/wallet-service)

**Wallet Service** is a modular Java backend that manages user wallets with deposits, withdrawals, transfers, real-time and historical balances. Built with **Java 21**, **Spring Boot**, **JPA**, **Flyway**, **PostgreSQL**, and **OpenAPI**, it emphasizes **auditability**, **idempotency**, and **transactional consistency**.

---

## 🌟 Objectives

Deliver a production-minded wallet service that:

* Exposes a clean **REST API** for wallet operations.
* Ensures **traceability** (auditable ledger of all mutations).
* Preserves **consistency** with transactional updates and locking.
* Supports **idempotency** for write endpoints.
* Documents the API via **Swagger UI** and covers core logic with tests.

> For containerized setup, operations, health, and smoke tests, see the **RUNBOOK** (one-page practical guide): [RUNBOOK.md](./RUNBOOK.md)

---

## 🧭 Scope & Non-Functional Requirements

* **Mission-critical:** all money mutations are **ACID** and fully **audit-logged** in the ledger. Failures rollback entirely.
* **High availability mindset:** the service is stateless; DB is the single stateful component. Healthchecks + readiness endpoints included.
* **Traceability:** every mutation writes an immutable **ledger entry** with `type`, `amount`, `idempotency_key`, optional `correlation_id`, and `metadata (JSONB)`.

---

## 🚫 Out-of-Scope (MVP)

To respect the delivery guideline, the following capabilities are intentionally **not** included in this MVP. They are candidates for future iterations and are tracked in the backlog (see **[BACKLOG.md](./BACKLOG.md)**).

* **Authentication / Authorization** – no identity provider, tokens, or role-based access control.
* **Rate Limiting / Throttling** – no per-client or per-endpoint limits beyond idempotency semantics.
* **Multi-Currency & FX** – wallets are single-currency (ISO-like code); no FX rates or cross-currency transfers.
* **Distributed Tracing** – no OpenTelemetry/trace propagation across services.
* **SLOs / Alerts** – no defined error/latency objectives or alerting rules/dashboards.
* **Multi-Region High Availability** – single-region assumption; no active-active or cross-region failover.

---

## 🧱 Architecture

**Hexagonal / Ports & Adapters** with clear module boundaries:

```bash
wallet-service/
├─ wallet-core          # Domain models & ports (Money, Wallet, LedgerEntry, service interfaces)
├─ wallet-persistence   # JPA entities, repositories, mappers (adapter to Postgres), Flyway migrations
├─ wallet-application   # Application services (WalletServiceImpl, TransferServiceImpl, orchestration, tx)
└─ wallet-api           # REST controllers, DTOs, validation, error mapping, OpenAPI config
```

Design highlights:

* **Idempotency**: all mutating endpoints require `Idempotency-Key`. The key is persisted (unique) in `ledger_entry.idempotency_key`, so retries are safe and return the first result.
* **Consistency & Concurrency**:

    * **Pessimistic write lock** when loading wallets for mutation (`SELECT ... FOR UPDATE`) to serialize concurrent writes.
    * **Optimistic lock** via `@Version` for safety on re-flush.
    * Transfers lock **both** wallets deterministically (sorted by UUID) to avoid deadlocks; operation is **atomic**.
* **Historical balance**: computed from ledger snapshots up to a given timestamp (`balanceAt(at)`).
* **Error handling**: validation → `400/422`, business rule violations → `422`, missing resources → `404`, idempotency conflicts handled gracefully, unexpected issues → `500` with safe error envelope.

---

## 🛠️ Stack

* **Language/Runtime:** Java 21
* **Frameworks:** Spring Boot (Web, Validation, Actuator), Spring Data JPA
* **DB & Migration:** PostgreSQL 16, Flyway
* **Docs:** Springdoc OpenAPI (Swagger UI)
* **Build:** Maven (multi-module), Docker (multi-stage)
* **Testing:** JUnit 5, AssertJ, MockMvc, Testcontainers, JaCoCo

---

## 🗄️ Data Model (PostgreSQL)

* **`wallet`**

    * `id (UUID, PK)`, `owner_id (UUID, unique)`, `currency (VARCHAR(3))`
    * `balance NUMERIC(20,2)`, `version BIGINT` (optimistic locking)
    * `created_at`, `updated_at` (UTC)
    * Indexes on `owner_id`, and uniqueness of `owner_id`.

* **`ledger_entry`**

    * `id (UUID, PK)`, `wallet_id (FK)`, `type (VARCHAR)`, `amount NUMERIC(20,2)`
    * `idempotency_key (VARCHAR(128), UNIQUE)`
    * `correlation_id (UUID, nullable)`, `metadata (JSONB, optional)`
    * `created_at (UTC)`, composite index `(wallet_id, created_at)` for historical queries.

**Migrations:** managed with **Flyway** (`V1__init.sql`, `V2__constraints.sql`, `V3__type_fixes.sql`, …). Schema is validated on boot (`ddl-auto=validate`) to keep DDL under version control.

---

## 📚 API Overview

Implemented endpoints (documented in Swagger/OpenAPI):

* **Create Wallet**: `POST /wallets`
* **Get Current Balance**: `GET /wallets/{id}/balance`
* **Get Historical Balance**: `GET /wallets/{id}/balance/at?at=...`
* **Deposit** *(requires `Idempotency-Key`)*: `POST /wallets/{id}/deposit`
* **Withdraw** *(requires `Idempotency-Key`)*: `POST /wallets/{id}/withdraw`
* **Transfer** *(requires `Idempotency-Key`)*: `POST /transfers`

OpenAPI & Swagger UI are auto-generated and always in sync with the code.

---

## ❗ Error Handling

Errors are returned with appropriate HTTP status codes and a simple JSON body,
kept stable across endpoints. The exact fields may vary slightly per case, but follow this shape:

```json
{
  "message": "Validation failed",
  "status": 400,
  "details": {
    "amount": ["must be greater than 0", "scale must be 2"]
  }
}
```

**Status map**

- **400 Bad Request** — invalid/missing fields or headers (e.g., missing `Idempotency-Key`).
- **404 Not Found** — resource not found.
- **409 Conflict** — idempotency key reused with a different payload.
- **422 Unprocessable Entity** — business rule violation (e.g., insufficient funds; zero/negative amount).
- **500 Internal Server Error** — unexpected error (safe message).
- **503 Service Unavailable** — transient infrastructure issues (retriable).

> Note: if running with default Spring Boot error responses, fields like `timestamp`, `error`, `message`, `path` may appear.

---

## 🔁 Idempotency Contract

Mutating endpoints (**deposit**, **withdraw**, **transfer**) are idempotent.

- **Header**: `Idempotency-Key: <opaque-uuid-or-token>`
- **Scope**: one key identifies one logical operation for a given payload.
- **Persistence**: stored uniquely in the ledger table (`ledger_entry.idempotency_key`).
- **Semantics**:
    - Same key **and** identical payload → returns the **same** HTTP status/body as the first call; writes happen **once**.
    - Absent header on mutators → **400 Bad Request**.
- **TTL**: not enforced in this MVP (keys persist for full auditability).

**Example:**
```bash
 curl -X POST "http://localhost:8080/wallets/{id}/deposit" \
   -H "Content-Type: application/json" \
   -H "Idempotency-Key: 5f8b7d8e-8f7a-4e2a-9123-0b2f1a4c9a01" \
   -d '{"amount":"100.00","currency":"BRL","metadata":{"source":"promo"}}'
```
---

## 🧰 Validation Rules (selected)
- `amount`: decimal, scale=2, > 0; reject 0.00 and negative values; prefer `@Digits(integer=18, fraction=2)` or equivalent service-level checks.
- `currency`: uppercase 3 letters ^[A-Z]{3}$; must match the wallet currency on mutators.
- `metadata`: optional JSON object.
- `at`: ISO-8601 instant in **UTC** for historical balance queries (`/balance/at?at=`).
- Headers: `Content-Type: application/json` on POSTs; `Idempotency-Key` required on mutators.
---

## ✅ Requirements Traceability

| Requirement (RF/RNF)                | Where it lives                                                                           | 
| ----------------------------------- |------------------------------------------------------------------------------------------| 
| RF1 – Create wallet                 | `wallet-api` controller → `wallet-application` service → `wallet-persistence` repository | 
| RF2 – Get current balance           | Controller → Service → Repository                                                        | 
| RF3 – Get historical balance (`at`) | Service computes from indexed ledger                                                     | 
| RF4 – Deposit                       | Idempotent write with ledger append                                                      | 
| RF5 – Withdraw                      | Enforces sufficient funds                                                                | 
| RF6 – Transfer                      | Atomic debit/credit with deterministic lock order                                        | 
| RNF1 – ACID & Audit                 | Single tx; ledger append-only; Flyway migrations                                         | 
| RNF2 – Concurrency safety           | Pessimistic lock + `@Version`                                                            | 
| RNF3 – Validation & errors          | Validations at DTO level; stable status codes & messages                                 | 
| RNF4 – Observability                | Actuator health/info                                                                     | 

> The full list of tests and JaCoCo reports are generated with mvn clean verify under each module's target/site/jacoco/.

---

## 🧪 Testing

* **Unit tests** for domain (`wallet-core`) and controllers (`wallet-api` via MockMvc standalone).
* **Integration tests** for application services (`wallet-application`) using **Testcontainers** (Postgres 16), `@SpringBootTest`, and **Flyway**.
* **JaCoCo** per module. Root aggregate is disabled by default (can be enabled via a Maven profile later).

Run all tests:

```bash
mvn clean verify
```

Module reports:

* `wallet-core/target/site/jacoco/index.html`
* `wallet-persistence/target/site/jacoco/index.html`
* `wallet-api/target/site/jacoco/index.html`
* `wallet-application/target/site/jacoco-it/index.html` (integration)

---

## 🔐 Assumptions

* One **currency per wallet** (3-letter ISO-4217 style, e.g., `BRL`, `USD`).
* Monetary amounts use **`BigDecimal` with scale 2**; any higher precision is rejected.
* **No overdraft**: withdrawals/transfer debits require sufficient balance.
* All **timestamps UTC** (`Instant`); API accepts **ISO-8601**.
* **Idempotency key** is **required** for mutating endpoints; reuse returns the original result.
* **Metadata** is an optional JSON object persisted as **JSONB** for audit/tracing.
* **Service is stateless**; session data is not stored in memory.

---

## 📦 Build & Run (developer quick start)

* Local build:

  ```bash
  mvn clean package -DskipTests
  ```
* Start via Docker & Compose: **see [RUNBOOK.md](./RUNBOOK.md)** (one-page operational guide with healthchecks, smoke tests, and troubleshooting).

* Once running:
  - Swagger UI: `http://localhost:8080/swagger-ui/index.html`
  - Actuator health: `GET /actuator/health` → `{"status":"UP"}`

---

## 🔁 Trade-offs

* Kept **security** (authn/z), **rate limiting**, and **FX conversion** out of MVP to respect the 6–8h guideline.
* Chose **pessimistic locking** for simpler correctness under concurrency; could evolve to **optimistic + retry** if throughput becomes a bottleneck.
* Historical balance computed from ledger with indexes; future optimization could add **periodic snapshots**.

---

## 📝 Time Tracking (approx.)

> **\~9 hours total** — setup & scaffolding (1h), persistence & migrations (1.5h), domain & services (3h), API & validation (1.5h), tests (1.5h), Docker & runbook (0.5h).

---

## 🤝 Contributions

This project was built for an engineering assessment. Feedback and improvements are welcome — feel free to open issues or PRs.
