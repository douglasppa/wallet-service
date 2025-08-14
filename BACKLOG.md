## 📌 Project Backlog – Wallet Service

This document contains planned improvements, technical enhancements, and ideas for future evolution of the **Wallet Service** project.

---

### ⚡ Quick Wins
Potential improvements that can be implemented quickly:
- [ ] API versioning (e.g., `/api/v1/...`).
- [ ] Separate Spring profiles (`dev`, `test`) with distinct DB settings in `application.yml`.
- [ ] Enrich Swagger/OpenAPI with more examples, enum descriptions, and header docs (Idempotency-Key).
- [ ] Standardized error shape for 4xx/5xx (already present, but expand examples in docs).
- [ ] CORS configuration for controlled frontend access.
- [ ] Add `/actuator/info` and basic app metadata (build, git commit).
- [ ] Command/script snippet in README to generate UUIDs for `Idempotency-Key`.
- [ ] Improve validation messages (human-readable constraints).

---

### 🚀 Planned Features
- [ ] Ledger pagination and filtering by date range for audit views.
- [ ] Wallet “freeze/unfreeze” (block operations on suspicious wallets).
- [ ] Refund/reversal flow (compensating entries) with correlation tracking.
- [ ] Currency allowlist + stronger ISO-4217 validation (configurable).
- [ ] Transfer correlation endpoint to retrieve an operation by `correlationId`.
- [ ] Optional periodic balance snapshots to speed up historical balance queries.
- [ ] Export audit data (CSV/JSON) for external reconciliation tools.
- [ ] Consistent error codes catalog (per endpoint and scenario).
- [ ] API client SDK generation from OpenAPI spec.

---

### 🧪 Testing
- [ ] **Integration tests for application services** using **Testcontainers** (Postgres 16), `@SpringBootTest`, and **Flyway** (cover deposit/withdraw/transfer happy paths, concurrency scenarios, and idempotency).
- [ ] Controller contract tests (MockMvc) covering DTO mapping and validation edge cases.
- [ ] Repository tests with realistic migrations (Flyway) and constraint checks.
- [ ] Mutation testing (e.g., PIT) for critical domain classes (`Money`, balance arithmetic).
- [ ] Basic performance test for high-volume deposit/transfer with concurrent clients.

---

### 🛠 Infrastructure Improvements
- [ ] Rate limiting for write endpoints (idempotent, but still good for load protection).
- [ ] Structured logging (JSON) and correlation IDs across request/response.
- [ ] Metrics via Micrometer/Prometheus and Grafana dashboards (latency, error rates, DB pool).
- [ ] Distributed tracing with OpenTelemetry (trace id in responses).
- [ ] CI/CD (GitHub Actions): build, test, coverage, static analysis (Spotless/Checkstyle), and security scan (Snyk/OWASP).

---

### 💡 Ideas
- [ ] Admin UI to visualize wallets, ledger entries, and historical balances.
- [ ] “Sandbox mode” to allow test funds that never hit production balances.
- [ ] Anomaly detection (simple rules) for rapid fraud signals.
- [ ] Multi-currency with FX rates and cross-currency transfers (future iteration).
