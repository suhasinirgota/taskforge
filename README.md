![CI](https://github.com/suhasinirgota/taskforge/actions/workflows/ci.yml/badge.svg)

# TaskForge

A task and sprint tracker REST API built from scratch to practise real backend engineering: a layered Spring Boot service, PostgreSQL with versioned migrations, automated tests, Docker, and CI.

## Features

- Create, read, rename, assign and delete tasks (Bug, Story, Epic) over a REST API
- Enforced status workflow: `TODO -> IN_PROGRESS -> DONE`. Invalid moves return `409 Conflict`
- Batch "advance" endpoint that is **atomic**: if one task fails, none are changed (transaction rollback)
- Paging and filtering by status, with a configurable maximum page size
- Input validation and one global exception handler giving consistent `400` / `404` / `409` JSON errors
- Health check via Spring Boot Actuator, `dev` and `prod` profiles, configuration through environment variables

## Tech stack

| Area | Tools |
|---|---|
| Language / framework | Java 21, Spring Boot 4.1, Spring MVC, Bean Validation |
| Data | Spring Data JPA, Hibernate, PostgreSQL 16, Flyway migrations |
| Testing | JUnit 5, Mockito, `@WebMvcTest`, Testcontainers, JaCoCo |
| DevOps | Docker, Docker Compose (multi-stage build), GitHub Actions |
| Build | Maven (wrapper included) |

## Run it (Docker only, no Java needed)

Requires Docker Desktop.

```
git clone https://github.com/suhasinirgota/taskforge.git
cd taskforge
docker compose up -d --build
```

Then open http://localhost:8080/api/tasks. Stop everything with `docker compose down` (add `-v` to also delete the database).

## Run it for development

```
docker compose up -d db
cd taskforge-api
.\mvnw.cmd spring-boot:run
```

On macOS/Linux use `./mvnw` instead of `.\mvnw.cmd`.

## API

| Method | Path | What it does |
|---|---|---|
| GET | `/api/tasks?status=&page=&size=` | List tasks (paged, optional status filter) |
| GET | `/api/tasks/{id}` | Get one task (`404` if missing) |
| POST | `/api/tasks` | Create a task. Body: `{"title":"Fix login crash","type":"BUG"}`. Returns `201` and a `Location` header |
| PUT | `/api/tasks/{id}` | Rename a task. Body: `{"title":"New title"}` |
| PUT | `/api/tasks/{taskId}/assignee/{userId}` | Assign a task to a user |
| PATCH | `/api/tasks/{id}/status` | Move a task to the next status (`409` if not allowed) |
| POST | `/api/tasks/advance` | Advance several tasks atomically. Body: `[1, 2, 3]` |
| DELETE | `/api/tasks/{id}` | Delete a task (`204`) |
| GET | `/api/users` | List users |
| GET | `/actuator/health` | Health check |

Task types are worth different story points: Bug = 3, Story = 5, Epic = 13.

## Tests

```
cd taskforge-api
.\mvnw.cmd verify
```

- 12 automated tests: Mockito unit tests for the service, `@WebMvcTest` tests for the controller, and repository tests that run against a **real PostgreSQL started by Testcontainers** (with the real Flyway migrations)
- Needs Docker running. The coverage report is created at `taskforge-api/target/site/jacoco/index.html`
- GitHub Actions runs the full build and test suite on every push and pull request

## Design decisions

- **Flyway instead of `ddl-auto=update`**: schema changes are reviewed SQL files in Git, each applied exactly once. Hibernate only validates the schema.
- **N+1 queries**: loading tasks with their assignees originally caused 1 + N queries. Fixed with a fetch join and an entity graph.
- **Indexes**: added on `assignee_id` and `status` in `V2__add_task_indexes.sql` after comparing `EXPLAIN ANALYZE` plans on 300,000 rows. The `status` index is not used by the planner for common values, because a sequential scan is cheaper there.
- **Testcontainers instead of H2**: tests run on the same database engine as production.
- **Externalised configuration**: database URL, user and password come from environment variables, so the same code runs locally and in Docker.

## Project structure

```
taskforge/
  core/                  plain-Java domain model and JUnit tests (the starting point)
  taskforge-api/         Spring Boot application
    src/main/java/...    controller, service, repository, model, dto, exception, config
    src/main/resources/  application*.properties and db/migration (Flyway)
    src/test/java/...    service, controller and repository tests
    Dockerfile
  docker-compose.yml     PostgreSQL + API
  .github/workflows/     CI pipeline
```

## What I learned

- **Inheritance and polymorphism:** `Task` is abstract, and `Bug`, `Story` and `Epic` each calculate their own points. A `List<Task>` still calls the right version at runtime.
- **Exceptions:** I used a checked exception for a business rule (a task can't move past DONE) and an unchecked one for a missing task, so I know when to use each.
- **Collections:** a `HashMap` finds a task by id without looping, which is much faster than searching a list.
- **Dependency injection:** Spring gives the controller its repository, so I never write `new TaskRepository()` myself.
- **DTOs:** the API returns `TaskResponse`, not the internal `Task`, so the JSON shape stays under my control.
- **Transactions:** `@Transactional` with `rollbackFor` makes a batch update all-or-nothing. I tested it with a failing task in the middle of a batch.
- **N+1 queries:** I watched Hibernate run 1 + N queries to load tasks with their assignees, then fixed it with a fetch join and an entity graph.
- **Database migrations:** Flyway applies each SQL file once. Editing an applied migration breaks its checksum, so changes always go in a new file.
- **Indexes:** `EXPLAIN ANALYZE` showed a full table scan turning into an index scan for a selective query, and that an index doesn't help when most rows match.
- **Testing:** unit tests with Mockito, web-layer tests with MockMvc, and repository tests on a real PostgreSQL with Testcontainers.
- **CI, Docker and Git:** GitHub Actions runs every test on each push, Docker Compose starts the whole system, and I practised branches, pull requests, merge conflicts and `revert` vs `reset`.