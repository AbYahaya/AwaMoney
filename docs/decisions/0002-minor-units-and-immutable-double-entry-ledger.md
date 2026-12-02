# ADR 0002: Minor Units & Immutable Double-Entry Ledger

- **Status:** Accepted
- **Date:** 2026-11-30

## Context
AwaMoney tracks group funds, contributions, reservations, and withdrawals. Floating-point arithmetic and mutable balance columns create rounding drift, race conditions, and weak auditability.

## Decision
- Represent all monetary values in **integer minor units** (e.g., `kobo` for `NGN`) using 64-bit integers (`long` / `BIGINT`) with an explicit currency code.
- Enforce a **single-currency invariant** per `Fund` and `LedgerAccount`.
- Record financial state changes using an **immutable double-entry journal** (`LedgerTransaction` + balanced `LedgerEntry` rows).
- Handle corrections, refunds, and reversals exclusively via **compensating journal entries**.
- Model withdrawal reservations as **ledger holds/transfers** (distinguishing settled, reserved, and available funds) rather than mutable balance or `reserved_amount` fields.

## Consequences
- Every naira/kobo change has an auditable trail and sums to zero across debits and credits per transaction.
- The ledger core must be implemented (Phase 5) before payment sandbox posting (Phase 6) and withdrawal governance (Phase 7) so downstream features never rely on temporary mutable balances.
