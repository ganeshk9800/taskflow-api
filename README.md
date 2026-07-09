# TaskFlow API

A layered Task Management REST API built with **Spring Boot 3**, **Java 17**, and **PostgreSQL**, secured with JWT authentication. Designed to demonstrate clean separation of concerns: **Controller → Service → Repository → Entity**.

## Architecture

```
Client
  │
  ▼
Controller   ← HTTP layer only (routing, request/response mapping, validation triggers)
  │
  ▼
Service      ← Business logic, transactions, authorization checks
  │
  ▼
Repository   ← Spring Data JPA interfaces, no manual SQL needed
  │
  ▼
Entity/DB    ← PostgreSQL (prod) / H2 in-memory (dev)
```

Cross-cutting concerns are handled separately:
- `security/` — JWT generation + validation, request filter
- `config/` — Spring Security filter chain, CORS
- `exception/` — centralized error handling (`@RestControllerAdvice`)
- `dto/` — request/response shapes, decoupled from entities

## Tech stack

- Java 17, Spring Boot 3.3 (Web, Security, Data JPA, Validation, Actuator)
- PostgreSQL (prod), H2 (dev/test)
- JWT auth via `jjwt`
- springdoc-openapi (Swagger UI)
- JUnit 5 + Mockito for unit tests
- Docker + GitHub Actions CI/CD
- Deploys to **Render** (Blueprint included)

## Running locally

Requires JDK 17+ and Maven (or use the included wrapper if you add one).

```bash
mvn spring-boot:run
```

This runs on the `dev` profile by default — an in-memory H2 database, no setup needed. The app starts on `http://localhost:8080`.

- Swagger UI: `http://localhost:8080/swagger-ui.html`
- H2 console: `http://localhost:8080/h2-console` (JDBC URL: `jdbc:h2:mem:taskflow`)
- Health check: `http://localhost:8080/actuator/health`

### Running with Docker Compose (Postgres included)

```bash
docker compose up --build
```

This builds the image and spins up a Postgres container, wired via `SPRING_DATASOURCE_*` env vars in `docker-compose.yml`.

### Running tests

```bash
mvn test
```

## API reference

All `/api/tasks/**` routes require a `Authorization: Bearer <token>` header.

| Method | Route                | Description                        |
|--------|-----------------------|------------------------------------|
| POST   | `/api/auth/register`  | Create an account, returns a JWT   |
| POST   | `/api/auth/login`     | Authenticate, returns a JWT        |
| POST   | `/api/tasks`           | Create a task                      |
| GET    | `/api/tasks`           | List your tasks (paginated, filter by `?status=`) |
| GET    | `/api/tasks/{id}`      | Get one task                       |
| PUT    | `/api/tasks/{id}`      | Update a task                      |
| DELETE | `/api/tasks/{id}`      | Delete a task                      |

Example:

```bash
curl -X POST http://localhost:8080/api/auth/register \
  -H "Content-Type: application/json" \
  -d '{"name":"Ada","email":"ada@example.com","password":"supersecret"}'

curl -X POST http://localhost:8080/api/tasks \
  -H "Authorization: Bearer <token>" \
  -H "Content-Type: application/json" \
  -d '{"title":"Ship the API","description":"Deploy to Render"}'
```

## Deployment (Render)

This repo includes `render.yaml`, a Render **Blueprint** that provisions both the web service and a managed Postgres database in one step.

1. Push this repo to GitHub.
2. On [render.com](https://render.com), choose **New → Blueprint**, and point it at your repo. Render reads `render.yaml` automatically.
3. Render will provision:
   - A **Docker web service** (builds from the included `Dockerfile`)
   - A **free Postgres database** (`taskflow-db`)
   - A random `JWT_SECRET`, auto-generated and injected as an env var
4. **One manual step:** Render's Postgres `connectionString` is a `postgres://...` URL, but Spring's JDBC driver needs a `jdbc:postgresql://...` prefix. After the first deploy, open the web service's **Environment** tab and edit `SPRING_DATASOURCE_URL` to prepend `jdbc:` — e.g. `jdbc:postgresql://<host>/<db>`. Redeploy.
5. Once live, your API is reachable at `https://taskflow-api-<hash>.onrender.com`, and Swagger UI at `/swagger-ui.html`.

Every push to `main` also runs `.github/workflows/ci.yml` (build + test) and `.github/workflows/deploy.yml` (builds and pushes a Docker image to GHCR; optionally pings a Render deploy hook if you set the `RENDER_DEPLOY_HOOK_URL` repo secret).

### Alternative: Railway
`railway up` with a `Dockerfile`-based deploy works the same way — create a Postgres plugin, copy its `DATABASE_URL`, and set `SPRING_DATASOURCE_URL`/`USERNAME`/`PASSWORD` env vars the same way as above.

## Environment variables

| Variable                  | Required | Default (dev)          | Notes |
|----------------------------|----------|--------------------------|-------|
| `SPRING_PROFILES_ACTIVE`   | No       | `dev`                     | `dev` or `prod` |
| `PORT`                     | No       | `8080`                    | Render sets this automatically |
| `JWT_SECRET`                | Prod: yes| dev placeholder included | Base64-encoded, 256-bit+ |
| `JWT_EXPIRATION_MS`         | No       | `86400000` (24h)          | |
| `SPRING_DATASOURCE_URL`     | Prod only| —                         | `jdbc:postgresql://...` |
| `SPRING_DATASOURCE_USERNAME`| Prod only| —                         | |
| `SPRING_DATASOURCE_PASSWORD`| Prod only| —                         | |

## Project structure

```
src/main/java/com/taskflow/
├── config/          SecurityConfig, CORS
├── controller/       AuthController, TaskController
├── service/           AuthService, TaskService, UserDetailsServiceImpl
├── repository/       UserRepository, TaskRepository (Spring Data JPA)
├── entity/            User, Task, TaskStatus
├── dto/                Request/response records
├── security/          JwtService, JwtAuthFilter
└── exception/        ResourceNotFoundException, ConflictException, GlobalExceptionHandler
```
