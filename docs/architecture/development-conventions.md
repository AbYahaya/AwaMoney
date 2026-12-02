# Development Conventions

These conventions keep AwaMoney modular, auditable, and safe to evolve from local MVP to production.

## 1. Git & Branching
- Work phase-by-phase on short-lived feature branches (`phase-1/backend-foundation`, `feat/ledger-posting`, etc.).
- Keep commits small, focused, and passing tests before merge.
- **Never** commit `.env`, API keys, webhook secrets, private keys, or real user data. Use synthetic/test data only.

## 2. Backend Module Boundaries (`apps/api`)
- All backend domains live in one deployable Spring Boot application (`identity`, `organizations`, `memberships`, `funds`, `ledger`, `payments`, `withdrawals`, `approvals`, `audit`, `notifications`, `reporting`).
- Modules communicate only through **explicit public service interfaces** or **transactional domain events**—never by reaching into another module's repositories or internal packages.
- Enforce module boundaries automatically in CI using Spring Modulith / ArchUnit tests.

## 3. Financial & Data Invariants
- **Money:** Store all monetary amounts as integer minor units (`long` / `BIGINT`, e.g., `kobo` for `NGN`). Never use `float` or `double`.
- **Currency:** Store currency explicitly (ISO-4217 code, e.g. `NGN`). A `Fund` and its `LedgerAccount`s share a single currency—never aggregate across currencies.
- **Immutability:** `LedgerTransaction` and `LedgerEntry` rows are append-only. Corrections, refunds, and reversals must be posted as compensating journal entries.
- **Derived Balances & Holds:** Do not rely on mutable balance or `reserved_amount` columns as accounting truth. Model withdrawal reservations as explicit ledger holds/transfers (`AVAILABLE` → `RESERVED`).
- **Time:** Store and transmit timestamps in UTC (`Instant` / `TIMESTAMPTZ`).
- **IDs:** Prefer UUIDs (`UUID` / `uuid` in PostgreSQL) for public resource identifiers.

## 4. API & Frontend Contract Sync
- Document REST endpoints with OpenAPI in `apps/api`, declaring explicit `produces = MediaType.APPLICATION_JSON_VALUE` on JSON controllers and returning Java `record` DTOs so OpenAPI generates strongly typed `application/json` schemas (avoiding `*/*` and untyped `Map` responses).
- Generate TypeScript types/client in `apps/web` from the OpenAPI specification (starting in Phase 2) so frontend and backend stay aligned.
- Enforce organization isolation and role/permission checks at the backend API/service layer on every request.
- Require idempotency keys on payment crediting, webhook processing, and payout initiation.

## 5. Testing Expectations
- **Unit tests:** Domain rules, ledger balancing, approval thresholds, validation.
- **Module tests:** Spring Modulith / ArchUnit boundary verification.
- **Integration tests:** Flyway migrations, PostgreSQL transactions, pessimistic/optimistic locking, and concurrency scenarios (duplicate webhooks, concurrent withdrawals, simultaneous approvals).
