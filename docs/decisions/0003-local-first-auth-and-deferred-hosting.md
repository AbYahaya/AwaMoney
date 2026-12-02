# ADR 0003: Local-First Build, Deferred Hosting & Auth Boundary

- **Status:** Accepted
- **Date:** 2026-11-30

## Context
Choosing a cloud hosting provider, external Identity Provider (IdP), or live payment processor before a working application exists leads to premature coupling and speculative cost/latency assumptions.

## Decision
- Build and test the entire MVP **locally first**; defer production hosting evaluation (Fly.io, AWS ECS/Fargate, EC2, Lambda) to Phase 10 using real measurements from the working app.
- Defer choosing an external IdP (e.g., Auth0, Cognito, Keycloak), but implement **real local authentication** in Phase 3 (Spring Security with password hashing + session cookies or JWTs) behind a clean `CurrentUser` / `AuthProvider` interface.
- Keep payment integration behind a provider interface using a **sandbox/mock adapter** until legal, compliance, and safeguarding arrangements are validated.

## Consequences
- No cloud accounts or paid SaaS dependencies are required during Phases 0–9.
- Authorization, tenant isolation, and signatory rules are tested end-to-end against real authenticated sessions from Phase 3 onward without locking into a vendor IdP.
