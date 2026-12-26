# Perfeccity WallCraft OS

WallCraft OS is a system for designing feature walls and specifying their production. It covers four steps:

- **Product Truth:** the SKU master.
- **Design Truth:** DXF-based wall layouts, validated DCEL zones, placements, a Reference BOM and publication.
- **Project Truth:** site configuration and the Actual BOM lifecycle.
- **TPS:** the Technical Production Specification PDF.

The system implements Technical Specification v1.4 as a Spring Modulith modular monolith.

| Layer | Technology |
|---|---|
| Backend | Java 21, Spring Boot 3.5, Spring Modulith 1.4, Spring Security, JPA/Hibernate, Flyway |
| Storage | PostgreSQL 16 (one schema per module), S3-compatible object storage (MinIO/AWS) or the local filesystem |
| PDF | OpenPDF |
| Frontend | React 19, TypeScript, Vite, React Router |
| 3D | Babylon.js through the shared `@wallcraft/babylon-core` library |
| Tests | JUnit 5, Spring Modulith verification, Testcontainers, MockMvc, Vitest, Playwright (manual smoke test) |

## Repository layout

```
backend/                Spring Boot application (7 Modulith modules)
frontend/               React SPA (7 MVP screens)
babylon/babylon-core/   @wallcraft/babylon-core — stateless Babylon.js primitives
contracts/              Canonical Parameter Dictionary (placeholder v1.0) and contract folders
docs/                   Architecture, engineering decisions, API, sample DXF
docker/                 Dockerfile and docker-compose (Postgres + MinIO + app)
pom.xml                 Maven aggregator
package.json            npm workspaces (frontend + babylon-core)
```

## Quick start (Docker)

```bash
docker compose -f docker/docker-compose.yml up --build
```

Open http://localhost:8080 and sign in with one of the development users:

| User | Password | Role | Workspace |
|---|---|---|---|
| `admin` | `admin` | ADMIN | SKU Master, New/Edit SKU |
| `designer` | `designer` | DESIGNER | Design Library (Designer), Designer Canvas |
| `consultant` | `consultant` | CONSULTANT | Design Library (Consultant), Consultant Canvas, Project PDF |

The `dev` profile loads sample SKUs (`db/sampledata`) and creates these users. Do not use the `dev` profile in production.

Without the `dev` profile the application counts as production. It refuses to start when the database password, the storage secret or an initial user's password is missing or a known default, or when the database still contains these development users with their public passwords.

## Local development

Prerequisites: JDK 21, Maven 3.9, Node 22, and Docker (for PostgreSQL and the integration tests).

```bash
# 1. Database
docker run -d --name wallcraft-pg -p 127.0.0.1:5432:5432 \
  -e POSTGRES_DB=wallcraft -e POSTGRES_USER=wallcraft -e POSTGRES_PASSWORD=wallcraft postgres:16-alpine

# 2. Backend on :8080 (filesystem storage in ./.wallcraft-storage)
cd backend && SPRING_PROFILES_ACTIVE=dev mvn spring-boot:run

# 3. Frontend on :5173 (proxies /api to :8080)
npm install && npm run dev
```

To walk through the whole flow:

1. As **admin**, review the SKUs.
2. As **designer**:
   1. Create a design and upload `docs/samples/straight-wall-3-zones.dxf`.
   2. Deselect the `NOTES` line and click *Validate geometry*. This gives 3 zones.
   3. Click inside a zone to place SKUs.
   4. Fill in the Reference BOM, click *Check rules*, then *Publish*.
3. As **consultant**:
   1. Pick the design in the library and create a project.
   2. Adjust dimensions, variants and the BOM.
   3. Run *Validate → Approve → Protect*, then open *Project PDF → Generate TPS*.

## Tests

```bash
mvn -f backend/pom.xml test   # unit + Modulith verification + Testcontainers end-to-end (needs Docker)
npm test                      # babylon-core geometry/colour tests
npm run build                 # type-check and production build of library + SPA
```

| Test | Covers |
|---|---|
| `ArchitectureTest` | `ApplicationModules.verify()`, exactly seven modules, no module depends on `project`; generates the module docs |
| `GeometryEngineTest`, `NoderTest`, `ArcApproximationTest` | DCEL pipeline: normal, degenerate and invalid inputs, and determinism |
| `BomValidatorTest` | Combinations (P, P+O, P+A, P+O+A), anchors, classification permissions, BR-90/BR-91 limits |
| `WallcraftFlowIntegrationTest` | End to end against PostgreSQL: access matrix, SKU identity rules, DXF → zones → placements → Reference BOM → publish → project → Actual BOM lifecycle → TPS PDF |

## Configuration

| Property / env var | Default | Purpose |
|---|---|---|
| `WALLCRAFT_DB_URL` / `_USER` / `_PASSWORD` | `jdbc:postgresql://localhost:5432/wallcraft`, `wallcraft`, no password (required outside `dev`) | Database connection |
| `WALLCRAFT_STORAGE_TYPE` | `filesystem` | `filesystem` or `s3` |
| `WALLCRAFT_STORAGE_ROOT` | `./.wallcraft-storage` | Root folder for filesystem storage |
| `WALLCRAFT_S3_ENDPOINT`, `_BUCKET`, `_REGION`, `_ACCESS_KEY`, `_SECRET_KEY`, `_PATH_STYLE` | — | S3 / MinIO settings |
| `wallcraft.security.bootstrap-users` | `[]` | Users created at startup if they are missing |
| `wallcraft.cpd.location` | `classpath:cpd/cpd-v1.0.json` | Parameter dictionary file (currently a **placeholder**, not the frozen G3 CPD) |

## Documentation

- [Architecture](docs/architecture/README.md), including the generated Modulith diagrams
- [Decision register](docs/decisions/engineering-decisions.md): owner decisions (OD-Q33), corrective actions, and provisional developer defaults that still require approval
- [Compliance audit v1.1](docs/compliance/compliance-audit-v1.1.md) and [test evidence](docs/compliance/test-evidence-v1.1.md). The implementation is **not** declared compliant or production-ready.
- [REST API](docs/api/README.md)
- [Data model / persistence ownership](docs/data-model/README.md), [contracts status](docs/contracts/README.md)
