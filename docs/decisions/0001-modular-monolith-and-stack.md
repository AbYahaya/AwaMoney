# ADR 0001: Modular Monolith & Core Stack

- **Status:** Accepted
- **Date:** 2026-11-30

## Context
AwaMoney needs strong transactional consistency across memberships, funds, ledger postings, and withdrawal approvals, while staying simple enough for rapid local development and low operational overhead in the MVP phase.

## Decision
- Build the backend as a **modular monolith** in **Java 21 + Spring Boot** (`apps/api`), with strict module boundaries enforced via Spring Modulith / ArchUnit.
- Build the frontend in **Next.js + TypeScript** (`apps/web`) consuming a REST API documented with **OpenAPI**.
- Use **PostgreSQL** for both application state and the financial ledger, managed via **Flyway** migrations and run locally via Docker Compose.
- Explicitly exclude microservices, Kubernetes, Redis, and external message brokers from the MVP.

## Consequences
- Single-database ACID transactions make ledger posting, idempotency, and withdrawal reservation straightforward to implement and test.
- Strict internal module boundaries preserve the option to extract a module later if scale or compliance ever requires it.
- Local development requires only Docker (for PostgreSQL), Java 21, and Node.js.
