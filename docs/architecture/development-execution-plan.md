# AWAMONEY — Development Execution Plan

**Local-first build • Modular monolith • Hosting decision deferred**

**Purpose:** Translate AwaMoney's product concept into an implementation sequence. Build and test locally first; evaluate hosting platforms only after a working application exists.

---

## 1. Product goal and scope

AwaMoney is a group payment-collection and financial-governance platform. Organizations can collect dues and other group funds; temporary funds can be created for specific purposes. The platform provides transparent records and controlled withdrawal workflows.

### Initial MVP capabilities
- User registration, login and account recovery.
- Create and manage organizations.
- Membership invitations, membership status and role assignments.
- Create temporary funds with purpose, optional target, dates and visibility settings.
- Payment initiation and provider-reference tracking (initially sandbox/mock).
- Payment verification and idempotent processing.
- Ledger-backed balances and transaction history.
- Withdrawal requests, configurable approval thresholds and signatory workflow.
- Audit trail for sensitive actions.
- Basic member and organization reporting.

### Explicitly out of scope for first MVP
- Live custody or pooled real funds until legal, compliance, safeguarding and provider arrangements are validated.
- Complex multi-provider payment orchestration.
- Microservices, Kubernetes, event sourcing, Redis, and multi-region architecture.
- Native mobile apps.
- Automated accounting exports beyond basic reports.
- Public crowdfunding marketplace/discovery.

---

## 2. Decisions and working assumptions

| Area | Working decision / status |
| --- | --- |
| Architecture | Modular monolith (enforced with Spring Modulith or ArchUnit); hosting provider undecided. |
| Frontend | Next.js + TypeScript, with generated OpenAPI client/types. |
| Backend | Java 21 + Spring Boot (working choice, deployment-neutral). |
| Database | PostgreSQL for application data and ledger; local Docker initially. |
| Migrations | Flyway. |
| API | REST; document with OpenAPI. |
| Local environment | Docker Compose for PostgreSQL; app services run locally. |
| Authentication | External IdP deferred; use local Spring Security (password hashing + HTTP-only session cookies or JWT) behind a clean `CurrentUser` / `AuthProvider` boundary. |
| Hosting | Compare Fly.io, AWS Lambda, ECS/Fargate, EC2 after baseline. |
| Payments | Sandbox/mock adapter initially; provider subject to review. |
| Money representation | Integer minor units (`kobo`), never floating point. |
| Ledger | Immutable double-entry journal; corrections via compensating entries. |
| Authorization | Backend-enforced; organization roles and financial permissions stored in DB. |

---

## 3. Suggested repository layout

```text
awamoney/
├── apps/
│   ├── web/                    # Next.js frontend
│   └── api/                    # Spring Boot modular monolith
├── infra/
│   └── local/                  # Compose and local scripts
├── docs/
│   ├── product/
│   ├── architecture/
│   ├── api/
│   └── decisions/              # ADRs
├── docker-compose.yml
├── .env.example
├── .gitignore
└── README.md
```

---

## 4. Backend module boundaries

| Module | Responsibilities |
| --- | --- |
| `identity` | User accounts, local auth integration, `CurrentUser` / `AuthProvider` boundary, account status. |
| `organizations` | Organization profiles and settings. |
| `memberships` | Invitations, membership, roles, access checks. |
| `funds` | Temporary funds, purpose, visibility, lifecycle. |
| `ledger` | Accounts, immutable journal entries, posting rules, holds/reservations and balance queries. |
| `payments` | Payment initialization, verification, provider adapter, webhook intake (posts into ledger). |
| `withdrawals` | Request lifecycle, limits, ledger reservation and payout status. |
| `approvals` | Approval policy, eligibility, approvals and rejection. |
| `audit` | Append-only record of sensitive/financial actions. |
| `notifications` | Notification abstraction. |
| `reporting` | Organization and fund summaries derived from ledger data. |

Keep modules in one deployable application initially. Use explicit services/interfaces (and transactional application events via Spring Modulith where appropriate) instead of unrestricted cross-module access, enforced via Spring Modulith or ArchUnit tests.

---

## 5. Data model — first pass

- `User`
- `Organization`
- `OrganizationMembership`
- `Invitation`
- `Fund`
- `LedgerAccount`
- `LedgerTransaction` / `Journal`
- `LedgerEntry`
- `PaymentIntent`
- `Payment`
- `ProviderEvent`
- `WithdrawalRequest`
- `Approval`
- `AuditEvent`
- `Notification`

Define relationships, unique constraints, indexes, lifecycle states and access rules before migrations. In particular, define the chart of accounts (Organization-level vs. Fund-level vs. external clearing/fee accounts) before writing ledger migrations. This is a draft entity list, not a final schema.

---

## 6. Financial correctness and security requirements

- Represent amounts in integer minor units and store currency explicitly.
- Enforce a single-currency invariant per `Fund` and `LedgerAccount` so mixed minor units can never be summed.
- Use database transactions and suitable locking/constraints to prevent concurrent overspending.
- Post journal entries atomically; journal entries are immutable.
- Use compensating transactions for corrections, refunds and reversals.
- Do not treat a mutable balance field as accounting truth; derive balances or maintain validated projections.
- Distinguish settled, reserved and available funds.
- Model withdrawal reservations as ledger holds/transfers (e.g. moving funds from `AVAILABLE` to `RESERVED` sub-accounts or hold entries) rather than a mutable `reserved_amount` column on `Fund`.
- Revalidate details and eligibility before execution; approvals are invalidated if material details change.
- Use idempotency keys for payment crediting, webhook processing and payout initiation.
- Verify webhook signatures; safely handle duplicate and out-of-order provider events.
- Audit role changes, approvals, payouts, payment status changes and privileged actions.
- Enforce organization isolation at the API/service layer.
- Keep secrets out of source control.
- Backups, recovery, monitoring and reconciliation are required before real-money operation.
- Do not launch custody or real-money payout flows until legal, regulatory, provider and safeguarding requirements are confirmed.

---

## 7. Execution phases and deliverables

### Phase 0 — Product and technical foundation
Create repo, README, development conventions, initial ADRs, local Docker Compose for PostgreSQL, `.env.example` and CI checks.
- **Exit deliverable:** Repo, local DB, CI baseline, architecture notes.

### Phase 1 — Backend foundation
Create Spring Boot project; establish modules (and module-boundary tests); configure PostgreSQL, Flyway, validation, error handling, OpenAPI, health endpoint and tests.
- **Exit deliverable:** Bootable API, first migration, integration test.

### Phase 2 — Frontend foundation
Create Next.js app; layout, navigation, reusable components, OpenAPI-generated TypeScript types/client (e.g. `openapi-typescript`), environment config and dashboard shell.
- **Exit deliverable:** Web app runs locally and connects to API with typed contracts.

### Phase 3 — Identity and organizations
Local user/auth foundation behind `CurrentUser` / `AuthProvider` boundary; organization creation; membership, invitations, roles and permission tests.
- **Exit deliverable:** Users can register, authenticate, and create/manage organizations and members.

### Phase 4 — Temporary funds
Fund creation, lifecycle, visibility, payment page, contributor reference, mutability rules and access rules.
- **Exit deliverable:** Fund creation and overview.

### Phase 5 — Ledger
Chart of accounts, account structure, journal posting, balanced-entry invariant, hold/reservation mechanics, transaction queries, derived balance projections and tests.
- **Exit deliverable:** Ledger posting, reservations and derived balances.

### Phase 6 — Payment sandbox
Provider interface, sandbox/mock initialization, verification, parameterized webhook endpoint, idempotent event processing and direct posting into the ledger.
- **Exit deliverable:** Payments simulated, safely recorded and posted to the ledger.

### Phase 7 — Withdrawal governance
Request, ledger reservation, approval policy, rejection, cancellation, payout adapter stub and lifecycle.
- **Exit deliverable:** Simulated withdrawal approval end-to-end.

### Phase 8 — Reports and audit
Audit events, fund/org views, export basics, pagination and filters.
- **Exit deliverable:** Transparent, auditable views.

### Phase 9 — Security and reliability
Threat review, authorization/concurrency tests, backups, recovery, logging, rate limiting and reconciliation design.
- **Exit deliverable:** MVP readiness checklist.

### Phase 10 — Hosting evaluation
Deploy baseline to Fly.io and AWS candidates; compare cost, latency, complexity, DB connectivity and observability.
- **Exit deliverable:** Hosting decision based on measured results.

---

## 8. Initial API surface (draft)

| Area | Example endpoints |
| --- | --- |
| Organizations | `POST /organizations`; `GET /organizations`; `GET /organizations/{id}`; `PATCH /organizations/{id}` |
| Memberships | `POST /organizations/{id}/invites`; `GET /organizations/{id}/members`; `PATCH /memberships/{id}` |
| Funds | `POST /funds`; `GET /funds/{id}`; `PATCH /funds/{id}`; `GET /funds/{id}/transactions` |
| Payments | `POST /payments/initialize`; `GET /payments/{reference}`; `POST /webhooks/payments/{provider}` |
| Withdrawals | `POST /funds/{id}/withdrawals`; `GET /funds/{id}/withdrawals`; `GET /withdrawals/{id}`; `POST /withdrawals/{id}/approvals`; `POST /withdrawals/{id}/reject`; `POST /withdrawals/{id}/cancel` |
| Ledger | `GET /organizations/{id}/ledger`; `GET /organizations/{id}/balances`; `GET /funds/{id}/report` |

Names and payloads are provisional. Define contracts, authorization semantics, and post-activity mutability rules (e.g. locking `currency` and `organizationId` on `PATCH /funds/{id}` once payments or withdrawals exist) before implementation.

---

## 9. Local developer setup target

- Use Linux Mint/Ubuntu-compatible tooling and VS Code. Install Java 21, Maven (or Maven Wrapper), Node.js via `nvm`, Docker Engine and Compose plugin, Git and VS Code.
- Run PostgreSQL using `docker compose up -d`.
- Run Spring Boot from VS Code or `./mvnw spring-boot:run`.
- Run Next.js from its app directory using `npm run dev`.
- Use Flyway migrations in development.
- Run backend unit, module-boundary, and integration tests before commits.
- Use mock payment provider until sandbox integration is deliberately introduced.
- Generate exact installation commands at Phase 0 after verifying what is already installed.

---

## 10. Testing strategy

| Test level | Focus |
| --- | --- |
| Unit | Domain rules, approval policy, ledger posting and validation. |
| Architecture / Module | Module boundary enforcement (Spring Modulith / ArchUnit). |
| Integration | Repositories, migrations, transactions and module boundaries. |
| API | Request validation, contracts, auth and authorization. |
| Concurrency | Duplicate events, concurrent withdrawal attempts and simultaneous approvals. |
| Security | Tenant isolation, privilege escalation, secrets and webhook authenticity. |
| End-to-end | Organization through simulated payment and withdrawal. |
| Operational | Backup/restore, reconciliation, logs and rollback. |

---

## 11. Hosting evaluation criteria

- Monthly cost at low traffic, including database, storage, networking and backups.
- Scale-to-zero behavior and wake-up latency.
- Container deployment and Java support.
- Database connections and networking/security configuration.
- Persistent storage and backup/restore.
- Secrets, logs, metrics, alerting and rollback.
- Operational effort and debugging.
- Region latency and availability.
- Portability and exit strategy.

| Candidate | Evaluation |
| --- | --- |
| Fly.io | Dockerized Spring Boot; autostop behavior, storage/network charges, database options. |
| AWS Lambda | Java deployment, cold start/SnapStart suitability, RDS Proxy/VPC connection-pooling complexity and supporting costs (note: typically higher operational friction for Spring Boot + PostgreSQL at MVP scale). |
| AWS ECS/Fargate | Container deployment, minimum cost and operational tradeoffs. |
| EC2 | Conventional server baseline, persistent compute and maintenance. |

---

## 12. Project working practices

- Work phase-by-phase; define contracts and rules before downstream modules.
- Record significant choices as Architecture Decision Records (ADRs).
- Keep provider integrations behind interfaces.
- Use feature branches and small commits.
- Never commit `.env` files, credentials, provider secrets or sensitive user data.
- Use synthetic/test data.
- Define acceptance criteria and tests for each feature.
- Keep a list of undecided items and revisit with evidence.

---

## 13. Immediate next steps

1. Create the `awamoney` monorepo and baseline documentation.
2. Verify Java, Node, Git and Docker versions on the development machine.
3. Install/configure tooling only where needed.
4. Start PostgreSQL with Docker Compose.
5. Initialize Spring Boot API and Next.js frontend.
6. Implement health check, initial migration, CI build and local README instructions.
7. Review the foundation before beginning identity and organization features.

---

## 14. Decisions deliberately deferred

- Production hosting platform and region.
- Frontend hosting platform.
- External authentication/IdP provider (local Spring Security auth used for MVP behind an abstraction).
- Payment provider and permitted operating model.
- Production database hosting and backup/recovery plan.
- Custody, settlement, safeguarding and licensing arrangement.
- Notification provider.
- Advanced queues and worker topology.
- Production monitoring/alerting provider.

**Guiding principle:** Build a reliable, testable local application first. Keep it portable, measure deployment options with the working system, and make infrastructure decisions with evidence.
