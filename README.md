# Core Banking Platform

A miniature core-banking platform focused on getting the *hard 20%* right:
correctness under concurrency, money-handling integrity, and auditability —
the things a real bank's engineering org actually gets graded on.

This repo ships seven backend services to production quality rather than
many services to demo quality, plus a [Next.js frontend](frontend/) that
actually exercises all of them end to end. Everything else (Statements,
Elasticsearch, MinIO, an Admin/Analytics dashboard) is a documented
roadmap, not half-built. Every service exposes interactive API docs at
`/swagger-ui.html` (springdoc-openapi).

## Frontend

[`frontend/`](frontend/) is a Next.js 16 (App Router) + TypeScript +
Tailwind dashboard: register/login, open accounts, transfer money, add and
OTP-verify beneficiaries, issue and manage cards, apply for loans and pay
down the schedule, and view fraud alerts/notifications. See
[frontend/README.md](frontend/README.md) for stack details. No API gateway
exists yet, so it calls each backend service directly on its own port —
CORS is configured on every service for `http://localhost:3000` to allow
this.

## Services

### `ledger-service` — double-entry transaction engine
- **Double-entry ledger**: every transfer writes balanced `DEBIT`/`CREDIT`
  rows to an append-only `journal_entries` table. `accounts.balance_minor`
  is a cached projection, not the source of truth.
- **Money as integer minor units** (`common/Money`), never floating point.
- **Idempotency**: `transactions.idempotency_key` has a unique DB
  constraint. A retried request either short-circuits to the prior result
  or loses a race on the constraint and returns that result — never
  double-executes.
- **Optimistic concurrency control**: `Account.version` (`@Version`). Two
  transfers racing on the same account cause one to fail at commit and be
  retried with fresh data, instead of silently corrupting the balance.
- **Transactional outbox + relay**: the `transaction-created` event is
  written to `outbox_events` in the *same* DB transaction as the ledger
  mutation, solving the dual-write problem between Postgres and Kafka. A
  scheduled [`OutboxRelay`](ledger-service/src/main/java/com/bankingm/ledger/outbox/OutboxRelay.java)
  polls unpublished rows every 500ms and publishes them via
  [`KafkaEventPublisher`](ledger-service/src/main/java/com/bankingm/ledger/outbox/KafkaEventPublisher.java),
  wrapped in a Resilience4j circuit breaker + retry — if Kafka is down, the
  breaker trips and rows simply stay unpublished until it recovers
  (at-least-once delivery; downstream consumers must be idempotent, and are).
- **Redis-backed balance cache**: `GET /api/v1/accounts/{accountNumber}/balance`
  is `@Cacheable` with a 30s TTL, explicitly evicted for both legs of a
  transfer immediately after the ledger mutation.
- **Account opening**: `POST /api/v1/accounts` opens a checking or savings
  account for a given owner email (a denormalized reference to
  auth-service's `User`, not a foreign key — services own their data
  independently), with a generated account/routing number, per-type
  interest rate, and a default daily limit. `GET
  /api/v1/accounts/owner/{email}` lists an owner's accounts; freeze/unfreeze
  endpoints flip `AccountStatus` and a frozen account's `debit()` throws
  before any balance mutation happens.
- **Beneficiaries with OTP verification + cooling-off period**: a transfer
  can't go to an arbitrary account number when a `beneficiaryId` is
  supplied — the beneficiary must have been added, OTP-verified, and past
  its 24h cooling-off window, and the amount must be within its per-transfer
  limit. This is the standard defense against "add beneficiary, immediately
  drain the account" account-takeover fraud. See
  [`Beneficiary.java`](ledger-service/src/main/java/com/bankingm/ledger/domain/Beneficiary.java)
  for the state machine and
  [`BeneficiaryTest`](ledger-service/src/test/java/com/bankingm/ledger/domain/BeneficiaryTest.java)/[`BeneficiaryTransferTest`](ledger-service/src/test/java/com/bankingm/ledger/service/BeneficiaryTransferTest.java)
  for proof the rules are actually enforced on the transfer path, not just
  documented.
- **Proof, not just claims**:
  [`TransferConcurrencyTest`](ledger-service/src/test/java/com/bankingm/ledger/service/TransferConcurrencyTest.java)
  fires 500 concurrent transfers across a pool of accounts via
  Testcontainers-backed Postgres and asserts total system balance is
  conserved and every transaction's journal entries balance to zero.
  [`OutboxRelayTest`](ledger-service/src/test/java/com/bankingm/ledger/outbox/OutboxRelayTest.java)
  proves a committed transfer actually lands on the Kafka topic via
  Testcontainers Kafka.

### `auth-service` — authentication & session security
- JWT access tokens (short-lived) + **rotating refresh tokens** (one-time
  use, chained by `familyId`).
- **Refresh-token reuse detection**: if an already-rotated token is
  presented again (a strong signal of token theft/replay), the entire
  token family is revoked, forcing re-authentication.
- Refresh tokens are stored as **SHA-256 hashes only** — a DB leak alone
  can't be used to mint valid sessions.
- BCrypt password hashing, RBAC roles (`CUSTOMER`, `EMPLOYEE`, `MANAGER`,
  `AUDITOR`, `ADMIN`), Redis-backed rate limiting on login/refresh.

### `fraud-service` — deterministic, explainable risk scoring
- Consumes `transaction-created` and evaluates three independent rules —
  high amount, transaction velocity (N transfers from one account within a
  window), and night-hours activity — each contributing a score and a
  human-readable reason. **Deliberately not a black-box ML model**: a
  bank's fraud decisions need to be explainable to a customer, an auditor,
  and a regulator.
- Publishes a verdict to `fraud-check` and persists every evaluation (not
  just flagged ones) to `fraud_alerts` for later analysis.
- [`FraudRulesEngineTest`](fraud-service/src/test/java/com/bankingm/fraud/service/FraudRulesEngineTest.java)
  exercises all three rules independently.

### `audit-service` — tamper-evident immutable log
- Consumes `transaction-created` and `fraud-check`, appends each event to a
  **hash-chained** log: `recordHash = SHA256(prevHash | eventType |
  aggregateId | payload)`. Appends are serialized via `SELECT ... FOR
  UPDATE` on a single-row chain-head table so concurrent consumers can
  never race on "what's the current tail".
- `GET /api/v1/audit/verify` recomputes the entire chain from genesis and
  reports the first tampered record, if any.
- [`AuditLogServiceTest`](audit-service/src/test/java/com/bankingm/audit/service/AuditLogServiceTest.java)
  directly mutates a historical row via a bulk update (simulating an
  operator editing the DB out-of-band) and asserts the chain verification
  catches it.

### `notification-service` — simulated delivery with idempotent consumption
- Consumes `fraud-check` and turns flagged transactions into a (simulated,
  logged) customer alert.
- A unique constraint on `(transaction_id, type, channel)` makes
  re-processing the same Kafka message (redelivery after a crash before
  offset commit) a no-op instead of a duplicate notification —
  [`NotificationServiceTest`](notification-service/src/test/java/com/bankingm/notification/service/NotificationServiceTest.java)
  proves this directly.

### `card-service` — debit/credit card lifecycle
- Issue, freeze/unfreeze, set daily limit, change PIN, report-lost (which
  permanently blocks the old card and auto-issues a replacement linked to
  the same account and limit).
- **The full card number (PAN) is never persisted** — only a masked display
  value and a SHA-256 hash exist on the row, mirroring how a real issuer
  keeps PANs out of application databases (PCI-DSS scope reduction). PINs
  are BCrypt-hashed, never stored or logged in plaintext.
- Card status is a small explicit state machine (`ACTIVE → FROZEN →
  ACTIVE`, `* → BLOCKED` on report-lost, `BLOCKED → REPLACED`) enforced in
  [`Card.java`](card-service/src/main/java/com/bankingm/card/domain/Card.java)
  and covered by [`CardTest`](card-service/src/test/java/com/bankingm/card/domain/CardTest.java).

### `loan-service` — credit scoring, EMI, repayment schedules
- Deterministic, FICO-like credit scoring (300-850) from debt-to-income
  ratio, existing loan count, and late-payment history — same
  "explainable, not black-box" philosophy as fraud-service. Every score
  comes with the list of factors that produced it.
- EMI computed via the standard reducing-balance formula in `BigDecimal`
  (never `double`), with the final installment absorbing any rounding
  remainder so the schedule always sums to exactly the principal — see
  [`LoanCalculator.java`](loan-service/src/main/java/com/bankingm/loan/service/LoanCalculator.java)
  and [`LoanCalculatorTest`](loan-service/src/test/java/com/bankingm/loan/service/LoanCalculatorTest.java).
  Loan decisions are synchronous (no manual underwriter queue) — a
  documented simplification, not an oversight.

## Why these specific design choices

| Decision | Reasoning |
|---|---|
| Double-entry over mutable balance | Matches how real cores work; makes every balance change independently auditable and reconstructible from history |
| Optimistic over pessimistic locking | No held row locks during a transaction → no deadlock ordering required, better throughput under low-conflict contention; tradeoff is retry logic on the write path |
| Outbox + relay over direct Kafka publish | Avoids the dual-write problem — a DB commit succeeding while the Kafka publish fails (or vice versa) would silently desynchronize the ledger from downstream fraud/audit/notification consumers |
| Idempotency key as a DB unique constraint, not an in-memory cache | Survives service restarts and works correctly across multiple service instances behind a load balancer |
| Refresh-token family revocation over single-token revocation | A stolen-and-replayed token means the attacker and the legitimate user are now on diverging chains; only revoking everyone downstream of the fork closes the hole |
| Deterministic rules over ML for fraud | A bank must be able to explain *why* a transaction was flagged, to the customer and to a regulator; a rules engine gives that for free |
| Hash-chained audit log over a plain append-only table | A plain table only prevents accidental loss; a hash chain makes *tampering* detectable, which is the actual compliance requirement |
| Fraud-service keeps its own copy of transaction facts (via events) instead of querying ledger-service's DB | Preserves service boundaries — no service reaches into another's database, only its published events |
| Beneficiary cooling-off period enforced in the transfer path, not just at add-time | An attacker who compromises a session can still *add* a beneficiary; the point is to make that beneficiary useless for 24h so the customer has time to notice and react |
| Full card PAN never persisted, only mask + hash | Standard PCI-DSS scope reduction — a stolen database backup contains nothing usable as a card number |
| Loan decisions are synchronous/deterministic, not queued for human review | Keeps the module self-contained for a portfolio project; documented as a simplification a real bank would not make |
| Each service gets its own Postgres **schema** in the shared `bankingm` database | All 7 services' Flyway migrations start at `V1`; without separate schemas they'd share one `flyway_schema_history` table and silently skip each other's migrations |

## Architecture

```
                     ┌──────────────┐
           Client → │ auth-service  │
                     │ (JWT, RBAC)   │
                     └──────┬───────┘
                            │
                            ▼
                     ┌────────────────┐        outbox relay        ┌───────────────┐
           Client → │ ledger-service │ ── transaction-created ──▶ │     Kafka     │
                     │ (double-entry, │                            └───────┬───────┘
                     │  idempotency,  │                     ┌──────────────┼──────────────┐
                     │  outbox, Redis │                     ▼              ▼              ▼
                     │  balance cache)│           ┌────────────────┐ ┌───────────┐ ┌─────────────────┐
                     └───────┬────────┘           │ fraud-service  │ │  audit-   │ │ (audit-service   │
                             │                     │ (rules engine, │ │  service  │ │  also consumes   │
                             ▼                     │  fraud-check → )│ │ (hash-    │ │  fraud-check)    │
                        PostgreSQL                 └───────┬────────┘ │  chained) │ └─────────────────┘
                                                            │          └───────────┘
                                                            ▼
                                                  ┌─────────────────────┐
                                                  │ notification-service│
                                                  │ (fraud-check →      │
                                                  │  simulated alert)   │
                                                  └─────────────────────┘
```

`card-service` and `loan-service` are intentionally standalone in this
diagram — they own their own Postgres schema and don't yet publish or
consume Kafka events (e.g. a loan disbursement doesn't yet trigger a
ledger deposit). That wiring is future work, not an oversight; see Roadmap.

Every arrow into Kafka is at-least-once; every consumer is written to be
safe under redelivery (idempotency keys, unique constraints, or — for the
audit log — natural idempotence of appending the same fact twice being
merely wasteful, not incorrect... note this is the one consumer that is
*not* strictly redelivery-safe today, see Known gaps below).

### Database isolation

All 7 services share a single Postgres instance in docker-compose (one
container, less to run), but each owns its own **schema** (`auth`,
`ledger`, `fraud`, `audit`, `notification`, `card`, `loan`) via
`spring.flyway.schemas` / `hibernate.default_schema`. This is deliberate:
every service's Flyway migrations independently start at `V1`, and without
separate schemas they'd all write to the same `flyway_schema_history`
table — Flyway would see "version 1 already applied" after the first
service's migration ran and silently skip every other service's schema
creation. Separate schemas keep the services logically as isolated as if
they had separate databases, while keeping the docker-compose file to one
Postgres container.

## Running locally

Requires Docker, Docker Compose, and JDK 21 (Maven wrapper not yet
committed — install Maven 3.9+ or use the Docker multi-stage build, which
only needs Docker).

```bash
docker compose up --build
```

| Service | Port | Swagger UI |
|---|---|---|
| auth-service | 8080 | `/swagger-ui.html` |
| ledger-service | 8081 | `/swagger-ui.html` |
| fraud-service | 8082 | `/swagger-ui.html` |
| audit-service | 8083 | `/swagger-ui.html` |
| notification-service | 8084 | `/swagger-ui.html` |
| card-service | 8085 | `/swagger-ui.html` |
| loan-service | 8086 | `/swagger-ui.html` |
| **frontend** | **3000** | — |
| Kafka | 9094 (host), 9092 (in-network) | |
| Redis | 6379 | |
| Postgres | 5432 (all services share one instance, separate schemas — see below) | |

Open http://localhost:3000 once everything is up — it redirects to
`/login`. Register a customer account, then log in and open a bank account
from the dashboard to start exercising the rest of the flows.

### Running the tests

```bash
mvn test   # from repo root; spins up Postgres/Kafka via Testcontainers per module
```

CI ([`.github/workflows/ci.yml`](.github/workflows/ci.yml)) runs the full
Testcontainers suite on every push/PR using GitHub-hosted runners' built-in
Docker.

## API sketch

```
POST /api/v1/auth/register   { email, password, role }
POST /api/v1/auth/login      { email, password } → { accessToken, refreshToken }
POST /api/v1/auth/refresh    { refreshToken }     → { accessToken, refreshToken }

POST /api/v1/transfers                        { idempotencyKey, fromAccountNumber, toAccountNumber, amountMinor, currency }
GET  /api/v1/accounts/{accountNumber}/balance  → { accountNumber, currency, balanceMinor }   (Redis-cached, 30s TTL)

GET  /api/v1/fraud-alerts/account/{accountNumber}

GET  /api/v1/audit?aggregateId={transactionId}
GET  /api/v1/audit/verify   → { intact, firstTamperedRecordId }

GET  /api/v1/notifications/account/{accountNumber}

POST /api/v1/beneficiaries              { ownerAccountNumber, beneficiaryAccountNumber, nickname, dailyLimitMinor }
POST /api/v1/beneficiaries/{id}/verify  { otp }

POST /api/v1/cards                       { accountNumber, cardType, dailyLimitMinor, initialPin }
GET  /api/v1/cards/account/{accountNumber}
POST /api/v1/cards/{id}/freeze | /unfreeze
PUT  /api/v1/cards/{id}/daily-limit      { dailyLimitMinor }
POST /api/v1/cards/{id}/change-pin       { oldPin, newPin }
POST /api/v1/cards/{id}/report-lost?newPin={pin}

POST /api/v1/loans/apply                 { accountNumber, loanType, principalMinor, termMonths, monthlyIncomeMinor, monthlyDebtMinor, existingLoansCount, latePaymentsCount }
GET  /api/v1/loans/account/{accountNumber}
GET  /api/v1/loans/{id}/schedule
POST /api/v1/loans/{id}/payments/{installmentNumber}/pay
```

Every service also serves a full interactive spec at `/swagger-ui.html`
and machine-readable OpenAPI JSON at `/v3/api-docs` (springdoc-openapi) —
the sketch above is for quick reference, not the source of truth.

## Known gaps (honest, not hidden)

- **JWTs are issued but not yet verified by any backend service.**
  auth-service signs and rotates them correctly, and the frontend attaches
  `Authorization: Bearer <token>` to every request, but no service (other
  than auth-service's own `permitAll` endpoints) has a filter that actually
  validates the token today. This is exactly why the API gateway is next
  on the roadmap — token verification belongs at the edge, once one
  exists, rather than duplicated across 7 services.
- **Beneficiary OTPs are surfaced in the API response when
  `bankingm.beneficiary.demo-mode=true`** (the local/docker-compose
  default) — since no real SMS/email provider is wired up, this is what
  makes the flow demoable end-to-end from the frontend. It's controlled by
  a single property specifically so it's obvious this must be `false`
  anywhere beyond a local demo; it's not just quietly hardcoded on.
- The audit-service consumer is not itself deduplicated against Kafka
  redelivery — a redelivered `transaction-created` message would append a
  second, distinct log entry (not a *tamper*, but a *duplicate* fact). A
  production version would key appends by `(eventType, aggregateId)` with
  a dedupe table, similar to notification-service.
- No Maven wrapper committed yet; building requires a local Maven 3.9+ or
  the Docker multi-stage build.
- No k6/load-test report is committed yet — see Roadmap.
- `card-service` and `loan-service` don't yet publish Kafka events — a loan
  disbursement doesn't create a ledger deposit, a card transaction doesn't
  exist as a concept yet. They're standalone modules today, not wired into
  the event-driven graph the other 5 services share.
- No API gateway / BFF in front of the 7 services yet — each is reached
  directly on its own port. A Spring Cloud Gateway would be the natural
  next piece (single entry point, JWT validation at the edge, routing).

## Roadmap (not yet built — intentionally out of scope so far)

- **Load & coverage evidence**: k6 load-test report (p50/p95/p99 at target
  concurrency), JaCoCo coverage report, both committed as reproducible
  artifacts rather than claimed numbers.
- **Observability**: Prometheus scrape config + Grafana dashboards for
  outbox lag, circuit-breaker state, cache hit ratio.
- **AI module**: statement upload → LLM expense categorization → budget
  suggestions, plus natural-language fraud explanations layered on top of
  the deterministic rules engine (explainable, not decision-making).
- **Event wiring for cards/loans**: loan disbursement → ledger deposit,
  card transactions → `transaction-created`, so fraud/audit/notification
  naturally extend to cover them.
- **API gateway**: Spring Cloud Gateway as a single entry point with JWT
  validation actually enforced at the edge (today's JWTs are issued and
  attached by the frontend but not verified by any service — see Known
  gaps), rather than each service validating tokens itself.
- **Later**: Customer/Statement services, Elasticsearch search, MinIO
  document storage, 2FA/TOTP, Admin/Analytics dashboard.
