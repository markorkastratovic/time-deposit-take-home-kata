# CLAUDE.md

## Stack

- Java 17 (language level), Maven
- Spring Boot 4.2 with **Spring WebFlux**: this is a fully **reactive** application
  - Use `Mono` / `Flux` end to end; never block (`.block()`, blocking I/O, JDBC) in request handling
  - Testing: JUnit Jupiter, AssertJ, `WebTestClient`, `StepVerifier` (reactor-test)
- PostgreSQL 18 via **Spring Data R2DBC**. No JDBC data access in the app; JDBC is used only by Flyway.
- **Flyway** migrations in `src/main/resources/db/migration`. Never edit a migration that has already been
  applied; add a new `V<n>__<description>.sql` instead.
- **MapStruct** for entity ↔ domain and read model ↔ DTO mapping; **Lombok** for constructors (`@RequiredArgsConstructor`).
- **Testcontainers** for integration tests (real Postgres).

## API

The kata allows **exactly two endpoints**:

- `GET /api/time-deposits` → 200, all time deposits with their withdrawals
- `POST /api/time-deposits/update-balances` → 204, applies one month of interest (not idempotent: every call adds interest again)

Do not add any other endpoints.

## Architecture

Hexagonal architecture. Base package `org.ikigaidigital`.

```
org.ikigaidigital
├── TimeDepositApplication          Spring Boot entry point
├── domain                          pure business logic
│   ├── model                       entities (TimeDeposit, Withdrawal)
│   └── service                     domain services (pure logic)
├── application                     use cases + ports
│   ├── input                       driving side
│   │   ├── command / commandhandler
│   │   └── query / queryhandler    query = queries + read models (GetAllTimeDeposits, TimeDepositWithWithdrawals)
│   └── output                      output ports (interfaces)
│       ├── repository              TimeDepositRepository (write), TimeDepositQueryRepository (read)
│       └── transaction             TransactionRunner
└── infrastructure                  adapters
    ├── input/rest                  controllers, dto, mapper
    ├── output/persistence          port implementations
    └── config                      Spring wiring
```

**Dependency rule:** `infrastructure` → `application` → `domain`. `domain` depends on nothing:
no Spring, no Reactor, no persistence.

### Domain
- `domain/model`: entities. `TimeDeposit` was moved here from `org.ikigaidigital` as a deliberate
  structural decision. Its public API (constructor, getters, `setBalance`) must NOT change.
- `domain/service`: domain services are pure logic: no repositories, no I/O. Interest calculation
  (one strategy per plan type) belongs here.
- `TimeDepositCalculator.updateBalance(List<TimeDeposit>)`: signature and behavior must stay unchanged.
- Logic that belongs to a single entity goes on the entity, not in a service (avoid an anemic model).

### Application (CQRS-style)
- Writes: commands + command handlers (e.g. `UpdateAllBalances` → `UpdateAllBalancesHandler`).
- Reads: queries + query handlers (e.g. `GetAllTimeDeposits` → `GetAllTimeDepositsHandler`).
- Handlers implement the use cases and only orchestrate: load via output ports → call domain → save.
  No business rules in handlers. There is no separate use-case `service` package.
- Handlers carry no Spring annotations; they are registered as beans in `infrastructure/config/ApplicationConfig`.
- Ports return `Mono` / `Flux`: Reactor is allowed in `application`, not in `domain`.
- Output ports are split by side:
  - Write port `TimeDepositRepository` (`findAllForUpdate`, `saveAll`) works with domain entities.
  - Read port `TimeDepositQueryRepository` returns **read models** (records in `application/input/query`,
    e.g. `TimeDepositWithWithdrawals`), not domain entities. Money in read models is `BigDecimal`.
- Query handlers do not touch the domain; they return what the read port gives them.
- **Concurrency (the service runs in multiple replicas):** any read-modify-write of balances must
  - run inside `TransactionRunner.inTransaction(...)`,
  - read with `findAllForUpdate()` (row lock, `ORDER BY id` to avoid deadlocks),
  - wrap the work in `Mono.defer(...)` so nothing touches the database before the transaction starts.

### Infrastructure
- `input/rest`:
  - controllers; response DTOs as records in `dto`
  - `mapper`: MapStruct `*ResponseMapper` (read model → DTO)
  - nested DTOs don't expose foreign keys (a withdrawal has no `timeDepositId`)
  - OpenAPI is code-first (springdoc)
- `output/persistence`: adapters implementing the output ports at the package root
  (`TimeDepositPersistenceAdapter` = write, `TimeDepositQueryPersistenceAdapter` = read), plus:
  - `entity`: table rows as records (`*Entity`)
  - `row`: flat join tuples (`*Row`), not entities
  - `mapper`: MapStruct mappers (`*EntityMapper`, `componentModel = "spring"`) and `TimeDepositRowAggregator`
  - `r2dbc`: Spring Data R2DBC repositories (`*R2dbcRepository`)
  - `transaction`: `SpringTransactionRunner` (TransactionRunner via `TransactionalOperator`)
- **Never map relationships in persistence** (no nested entities, no lazy loading). A read across tables is
  **one JOIN query** returning flat rows ordered by parent id, grouped with `bufferUntilChanged(parentId)` and an
  aggregator. Never one query per parent (no N+1).
- LEFT JOIN without children gives one row with null child columns: it must become an empty list, never `null`.
- Tables and columns are the README names in snake_case (`timeDeposits.planType` → `time_deposits.plan_type`).
- Money is `BigDecimal` / `NUMERIC(19,2)` everywhere, except the domain `TimeDeposit`, which keeps `Double`
  because its API is frozen.
- `config`: Spring wiring.

## Testing

- Test packages mirror the main packages.
- Unit tests: plain JUnit + Mockito; `StepVerifier` for reactive results.
- Integration tests (`*IntegrationTest`): `@SpringBootTest` + `@Import(TestcontainersConfiguration.class)`;
  prepare data and check database state with `DatabaseTestSupport` (plain SQL), not through the code under test.
- Controller tests: `@SpringBootTest(webEnvironment = RANDOM_PORT)` + `@AutoConfigureWebTestClient`.

## Commands

- Run tests: `mvn test` (needs Docker for the Testcontainers tests)
- Start the app: `mvn spring-boot:run` (port 8080). Needs Docker: Postgres is started automatically from
  `compose.yaml` and stopped on shutdown; data survives restarts.
- Reset the local database: `docker compose down` (in `java/`)

## Local test data

- The `local` profile (active by default on `mvn spring-boot:run`; set it manually in IntelliJ run configs)
  adds `classpath:db/seed` to the Flyway locations (`application-local.yaml`).
- `db/seed/R__seed_test_data.sql` is a repeatable, idempotent migration (fixed ids, `ON CONFLICT DO NOTHING`):
  it never runs in tests or production. Restarts keep updated balances; `docker compose down` resets them.
