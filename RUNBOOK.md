# Wallet Service — Runbook

This runbook describes how to build, run, verify, and operate the Wallet Service in containers.

## 1) Prerequisites
- Docker 24+ and Docker Compose v2
- Ports `8080` and `5432` available on the host
- Internet access to pull base images

## 2) Quickstart (dev)
From the repository root:
```bash
docker compose up --build -d
# Windows PowerShell: use 'docker compose' instead of 'docker-compose' if preferred
```
Check health:
```bash
curl -f http://localhost:8080/actuator/health
# => {"status":"UP"}
```
Open API docs:
- Swagger UI: http://localhost:8080/swagger-ui/index.html
- OpenAPI JSON: http://localhost:8080/v3/api-docs

## 3) First smoke test
Create a wallet:
```bash
curl -s -X POST http://localhost:8080/wallets \
-H "Content-Type: application/json" \
-d '{"ownerId":"00000000-0000-0000-0000-000000000001","currency":"BRL"}'
```
Deposit (idempotent):
```bash
IDEMP=$(uuidgen) # on Windows: powershell -command "[guid]::NewGuid().ToString()"
curl -s -X POST "http://localhost:8080/wallets/<WALLET_ID>/deposit" \
-H "Content-Type: application/json" \
-H "Idempotency-Key: $IDEMP" \
-d '{"currency":"BRL","amount":10.50,"metadata":{"source":"smoke"}}'
```
Current balance:
```bash
curl -s "http://localhost:8080/wallets/<WALLET_ID>/balance"
```
Historical balance:
```bash
curl -s "http://localhost:8080/wallets/<WALLET_ID>/balance/at?at=2025-08-11T18:08:00Z"
```

## 4) Configuration (env vars)
The container uses Spring Boot env variables:

| Variable                                    | Default                            | Description                        |
| ------------------------------------------- | ---------------------------------- | ---------------------------------- |
| `SPRING_DATASOURCE_URL`                     | `jdbc:postgresql://db:5432/wallet` | Postgres JDBC URL                  |
| `SPRING_DATASOURCE_USERNAME`                | `wallet`                           | DB user                            |
| `SPRING_DATASOURCE_PASSWORD`                | `wallet`                           | DB password                        |
| `SPRING_JPA_HIBERNATE_DDL_AUTO`             | `validate`                         | Ensure schema is managed by Flyway |
| `SPRING_FLYWAY_ENABLED`                     | `true`                             | Apply migrations on startup        |
| `SERVER_PORT`                               | `8080`                             | HTTP port                          |
| `MANAGEMENT_ENDPOINTS_WEB_EXPOSURE_INCLUDE` | `health,info`                      | Exposed actuator endpoints         |

## 5) Observability & Health
- Liveness/Readiness: `GET /actuator/health` returns `{"status":"UP"}` when the DB is reachable, the JPA context is initialized, and Flyway migrations have successfully applied.
- Logs: `docker logs -f wallet-api`

## 6) Database access (optional)
```bash
docker exec -it wallet-db psql -U wallet -d wallet -c "\dt"
docker exec -it wallet-db psql -U wallet -d wallet -c "select * from flyway_schema_history order by installed_rank;"
```

## 7) Idempotency
- All mutating endpoints (deposit, withdraw, transfer) require header Idempotency-Key.
- The service stores idempotency_key in the ledger to guarantee exactly-once semantics per key.
- Keys must be unique per operation; reusing a key for the same operation returns the same result (idempotent).

## 8) Common Issues & Fixes
### Port already in use
- `:8080` or `:5432` bound by another process.
- Fix: change host mapping in `docker-compose.yml` or stop conflicting process.

### Schema-validation: wrong column type ... currency
- Caused by column type mismatch (e.g., `CHAR(3)` vs `VARCHAR(3)`).
- Fix: ensure Flyway migrations are up-to-date; rebuild DB volume:
```bash
docker compose down -v
docker compose up -d --build
```
### 500 on deposit with JSON metadata
- Ensure `metadata` is a JSON object; the service persists it as `jsonb`:
```bash
{"metadata":{"source":"web","traceId":"abc-123"}}
```
### Actuator is DOWN
- Usually DB not healthy or migrations failed.
- Check `docker logs wallet-db` and `docker logs wallet-api`.

## 9) Build & Publish image (local registry example)
```bash
# Build
docker build -t wallet-service-api:0.1.0 .

# (Optional) Tag & push
docker tag wallet-service-api:0.1.0 registry.local/wallet-service-api:0.1.0
docker push registry.local/wallet-service-api:0.1.0
```

## 10) Safe operations
- All writes are transactional (@Transactional). If ledger insertion fails, the wallet balance update is rolled back.
- Transfers lock both wallets to prevent race conditions and ensure consistent debits/credits.

## 11) Tear down
```bash
docker compose down
# Remove DB data as well:
docker compose down -v
```