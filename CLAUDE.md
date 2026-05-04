# Clueness — Project Guide

## What this is
A Spring Boot 4 backend that searches nearby restaurants via the Google Places API v1,
with a pluggable async job scheduler backed by RabbitMQ, fronted by a Spring Cloud Gateway.

## Services

| Service | Directory | Port | Purpose |
|---|---|---|---|
| Backend | `clueness/` | 8081 | Restaurant API + job scheduler |
| Gateway | `gateway/` | 8080 | API Gateway / LB (auth, routing, circuit breaker) |
| RabbitMQ | Docker | 5672 / 15672 | Job message broker |

## Running everything

```bash
# From clueness/clueness/
docker compose up --build       # first time or after source changes
docker compose up -d            # subsequent runs (detached)
```

Pass secrets via env:
```bash
GOOGLE_PLACES_API_KEY=your-key docker compose up --build
```

RabbitMQ UI: http://localhost:15672 (guest / guest)

## Architecture

```
cron/DAG clients
      ↓
Gateway :8080  (ApiKeyAuthFilter → routes → CircuitBreaker fallback)
      ↓
Backend :8081
  ├── GET  /api/restaurants/nearby   → GooglePlacesService (Resilience4j: RateLimiter → CB → Retry)
  ├── POST /api/jobs                 → JobService (submit)
  └── GET  /api/jobs[/{id}]         → JobService (dashboard)
      ↓
  JobInformer (@Scheduled 5s)
      ↓ publishes JobMessage to RabbitMQ
  clueness.jobs.exchange → clueness.jobs.queue
      ↓ (infra failures → clueness.jobs.dlq)
  JobWorkerListener (@RabbitListener, 3–10 threads)
      ↓
  JobHandler.execute(job)
```

## Key files — Backend (`clueness/`)

| File | Role |
|---|---|
| `config/RabbitMQConfig.java` | Exchange, queue, DLQ, JSON converter, listener factory |
| `config/SchedulerConfig.java` | `@EnableScheduling` |
| `config/AppConfig.java` | `RestTemplate` bean |
| `scheduler/JobInformer.java` | Polls DB, publishes to RabbitMQ |
| `scheduler/JobWorkerListener.java` | `@RabbitListener` — executes jobs |
| `scheduler/JobMessage.java` | DTO: `{jobId, jobType}` |
| `service/JobHandler.java` | Interface every job type implements |
| `service/JobService.java` | submit / markRunning / markCompleted / markFailed |
| `service/jobs/PullRestaurantCommentsJobHandler.java` | Stub — fill in when ready |
| `service/GooglePlacesService.java` | Calls Google Places API v1 |
| `controller/RestaurantController.java` | `GET /api/restaurants/nearby` |
| `controller/JobController.java` | `POST /api/jobs`, `GET /api/jobs[/{id}]` |
| `model/Job.java` | JPA entity (H2 in dev, swap to Postgres for prod) |
| `model/JobType.java` | Enum — add new job types here |
| `model/JobStatus.java` | PENDING / RUNNING / COMPLETED / FAILED |

## Key files — Gateway (`gateway/`)

| File | Role |
|---|---|
| `filter/ApiKeyAuthFilter.java` | Validates `X-Api-Key` header on every request |
| `controller/FallbackController.java` | 503 response when circuit breaker opens |
| `resources/application.yml` | Routes + Resilience4j circuit breaker config |

## Resilience layers

### On the Google Places call (backend)
```
RateLimiter (10 req/s) → CircuitBreaker (50% fail → open 60s) → Retry (3×, exp backoff)
```
- 429 from Google → `QuotaExceededException` → no retry, CB counts as failure
- Circuit open → `CallNotPermittedException` → 503

### On each gateway route
- `CircuitBreaker(backendCB)` wraps every route
- Falls back to `GET /fallback/unavailable` → 503

## Adding a new job type
1. Add name to `model/JobType.java`
2. Create `@Component` implementing `JobHandler` in `service/jobs/`
3. The informer and worker auto-discover it — no other changes needed

## Design reference
`design.png` in the project root shows the high-level architecture diagram
that this codebase implements.

## Environment variables

| Variable | Where used | Default |
|---|---|---|
| `GOOGLE_PLACES_API_KEY` | Backend | `your-api-key-here` |
| `GATEWAY_API_KEYS` | Gateway | `dev-key-abc123,dev-key-def456` |
| `BACKEND_URI` | Gateway | `http://localhost:8081` |
| `SPRING_RABBITMQ_HOST` | Backend (Docker) | `localhost` |

## Data store
H2 in-memory (`jdbc:h2:mem:cluenessdb`).
Console at http://localhost:8081/h2-console during development.
Swap `spring.datasource.*` for Postgres when moving to production.
