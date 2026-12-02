# AwaMoney

Group payment-collection and financial-governance platform.

AwaMoney is built as a **local-first modular monolith** (Java 21 + Spring Boot, Next.js + TypeScript, PostgreSQL) with hosting and external IdP decisions deferred until a tested baseline exists.

See [docs/architecture/development-execution-plan.md](docs/architecture/development-execution-plan.md) for the full phased plan.

---

## Repository layout

```text
awamoney/
├── apps/
│   ├── web/                    # Next.js + TypeScript frontend (Phase 2)
│   └── api/                    # Spring Boot modular monolith (Phase 1)
├── infra/
│   └── local/                  # Docker init scripts & environment check
├── docs/
│   ├── product/                # Product specs & user flows
│   ├── architecture/           # Execution plan & development conventions
│   ├── api/                    # API contracts & notes
│   └── decisions/              # Architecture Decision Records (ADRs)
├── .github/workflows/          # CI baseline
├── docker-compose.yml          # Local PostgreSQL service
├── .env.example                # Local environment template
└── .gitignore
```

---

## Prerequisites & Local Tooling (Ubuntu / Linux Mint)

Verify what is installed on your machine:

```bash
./infra/local/verify-env.sh
```

Required tools:
- **Git** (`2.43+`)
- **Node.js** (`22+`, e.g. via `nvm`) and **npm**
- **Docker Engine** + **Docker Compose plugin**
- **Java 21 (JDK)** — required starting in **Phase 1** (Maven Wrapper `./mvnw` will be included in `apps/api`)

If Java 21 is not yet installed on Ubuntu/Linux Mint:

```bash
sudo apt update
sudo apt install -y openjdk-21-jdk
java -version
```

*(Optional)* If you prefer SDKMAN or need standalone Maven:

```bash
sudo apt install -y maven
```

---

## Quick start (Phase 0 — Local Database)

1. Create your local environment file (never commit `.env`):

   ```bash
   cp .env.example .env
   ```

2. Start PostgreSQL with Docker Compose:

   ```bash
   docker compose up -d
   docker compose ps
   ```

3. Confirm PostgreSQL is healthy:

   ```bash
   docker compose exec postgres pg_isready -U awamoney -d awamoney
   ```

4. Run the Spring Boot API locally (`apps/api`):

   ```bash
   cd apps/api
   ./mvnw spring-boot:run -Dspring-boot.run.profiles=local
   ```

   Useful endpoints once running:
   - API health: `http://localhost:8080/api/v1/health`
   - Actuator health: `http://localhost:8080/actuator/health`
   - OpenAPI JSON: `http://localhost:8080/v3/api-docs`
   - Swagger UI: `http://localhost:8080/swagger-ui.html`

5. Run backend unit, module-boundary, and Testcontainers integration tests:

   ```bash
   cd apps/api
   ./mvnw -B verify
   ```

   *(If Docker Hub pulls for `testcontainers/ryuk` stall on a slow network, run `TESTCONTAINERS_RYUK_DISABLED=true ./mvnw -B verify` once `postgres:16-alpine` is cached locally.)*

6. Run the Next.js frontend locally (`apps/web`):

   ```bash
   cd apps/web
   cp .env.example .env.local   # optional; defaults to http://localhost:8080
   npm install
   npm run dev
   ```

   Open `http://localhost:3000` in your browser. To regenerate TypeScript API types after backend endpoint changes:

   ```bash
   # From a running API:
   cd apps/web && npm run api:gen:live

   # Or from the saved spec (docs/api/openapi.json):
   cd apps/web && npm run api:gen
   ```

   Run frontend checks:

   ```bash
   cd apps/web
   npm run lint && npm run build
   ```

7. Stop PostgreSQL when finished:

   ```bash
   docker compose down
   ```

---

## Documentation

- [Development Execution Plan](docs/architecture/development-execution-plan.md)
- [Development Conventions](docs/architecture/development-conventions.md)
- [Architecture Decision Records (ADRs)](docs/decisions/README.md)
