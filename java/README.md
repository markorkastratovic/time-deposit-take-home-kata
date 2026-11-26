# XA Bank Time Deposit – Java solution

Reactive REST API for time deposits, built with **Spring Boot 4.2 WebFlux**, **PostgreSQL (R2DBC)** and
**hexagonal architecture**. It exposes exactly the two required endpoints:

| Method | Path | Response | What it does |
|---|---|---|---|
| `GET` | `/api/time-deposits` | `200` + JSON list | All time deposits, each with its withdrawals |
| `POST` | `/api/time-deposits/update-balances` | `204` | Applies one month of interest to every balance |

The API is described by an **OpenAPI 3.1 contract**: [`openapi.yaml`](openapi.yaml).

---

## Prerequisites

- **Java 17+** (built and tested with JDK 25, language level 17)
- **Maven 3.9+**
- **Docker** (running), for the local Postgres and for the Testcontainers tests

## Run the application

```bash
cd java
mvn spring-boot:run
```

This will:

1. Start **PostgreSQL** in Docker from [`compose.yaml`](compose.yaml) (via Spring Boot Docker Compose support).
2. Create the schema with **Flyway** (`src/main/resources/db/migration`).
3. Load **test data** (`local` profile, see [Test data](#test-data)).
4. Start the API on **http://localhost:8080**.

Stopping the app stops the container; data survives restarts. To reset to fresh test data:

```bash
docker compose down     # in java/
```

> Running from IntelliJ instead of Maven: set the working directory to `java/` and *Active profiles* to `local`,
> otherwise no test data is loaded.

## Trigger the endpoints with Swagger

1. Start the app (see above) and open **http://localhost:8080/swagger-ui.html**.
2. **See all time deposits:** expand **`GET /api/time-deposits`** → **Try it out** → **Execute**.
   The response lists 6 deposits with their withdrawals (see [Test data](#test-data)).
3. **Apply interest:** expand **`POST /api/time-deposits/update-balances`** → **Try it out** → **Execute**.
   Expected response: **`204`** (no body).
4. Run **`GET /api/time-deposits`** again: the balances of deposits 2, 3 and 6 increased, the others did not
   (they are within their interest-free period or past the student plan's one-year limit).
5. Every further `POST` applies **one more month** of interest (the call is intentionally not idempotent).

The machine-readable contract is also served live at `http://localhost:8080/v3/api-docs.yaml`
(and `/v3/api-docs` as JSON). Swagger UI and these documentation URLs are tooling, not part of the API.

### Same with curl

```bash
curl http://localhost:8080/api/time-deposits
curl -X POST -i http://localhost:8080/api/time-deposits/update-balances
```

Example response of `GET /api/time-deposits` (shortened):

```json
[
  { "id": 1, "planType": "basic", "balance": 10000.00, "days": 30, "withdrawals": [] },
  { "id": 6, "planType": "premium", "balance": 20000.00, "days": 46,
    "withdrawals": [
      { "id": 3, "amount": 500.00, "date": "2026-09-20" },
      { "id": 4, "amount": 250.00, "date": "2026-10-20" }
    ] }
]
```

## Test data

Loaded only with the `local` profile, from [`R__seed_test_data.sql`](src/main/resources/db/seed/R__seed_test_data.sql).
The deposits sit on the edges of the interest rules:

| id | plan | days | balance | after one `POST` | why |
|---|---|---|---|---|---|
| 1 | basic | 30 | 10000.00 | 10000.00 | no interest in the first 30 days |
| 2 | basic | 31 | 10000.00 | **10008.33** | 1% / 12 |
| 3 | student | 365 | 5000.00 | **5012.50** | 3% / 12, still within the first year |
| 4 | student | 366 | 5000.00 | 5000.00 | no interest after one year |
| 5 | premium | 45 | 20000.00 | 20000.00 | interest starts after 45 days |
| 6 | premium | 46 | 20000.00 | **20083.33** | 5% / 12 |

Deposits 2, 3 and 6 also have withdrawals. The seed is idempotent: restarts keep updated balances; use
`docker compose down` to start over.

## Interest rules

Monthly interest = `balance × annual rate / 12`, rounded half-up to cents:

- **Basic:** 1% per year
- **Student:** 3% per year, no interest after 1 year (from day 366)
- **Premium:** 5% per year, interest starts after 45 days (from day 46)
- No plan earns interest in the **first 30 days**. Unknown plan types earn no interest.

## Tests

```bash
mvn test          # needs Docker
```

- **Unit tests:** command/query handlers, mappers, row aggregator, interest strategies.
- **Characterization tests** for `TimeDepositCalculator` (73 cases): pin the original behavior, including its
  rounding quirks, so the refactoring could be proven to change nothing.
- **Integration tests with Testcontainers** (real Postgres): persistence adapters, the update use case including
  a **concurrency test** (two parallel updates must both apply; it fails without the row lock), and the REST API
  via `WebTestClient`.
- **Contract test** (`OpenApiContractTest`): fails if the API generated from the code differs from `openapi.yaml`.
  After an intended API change, regenerate the contract:

  ```bash
  mvn test -Dtest=OpenApiContractTest -Dopenapi.update=true
  ```

## Architecture

Hexagonal architecture with CQRS-style use cases. Details and conventions: [`CLAUDE.md`](CLAUDE.md).

```
org.ikigaidigital
├── domain            TimeDeposit, Withdrawal, TimeDepositCalculator + one InterestStrategy per plan
├── application       commands/queries + handlers (use cases), output ports (repositories, transactions)
└── infrastructure    REST controller + DTOs, R2DBC persistence adapters, Spring wiring
```

Dependencies point inwards only: `infrastructure → application → domain`. The domain has no Spring, Reactor or
persistence code.

Key decisions:

- **Interest calculation:** `TimeDepositCalculator.updateBalance` keeps its signature and behavior, but delegates
  to one `InterestStrategy` per plan type (`Basic`, `Student`, `Premium`). A new plan is a new strategy class
  registered in `ApplicationConfig`; the calculator does not change.
- **CQRS:** the write side (`UpdateAllBalances`) works with the domain model through `TimeDepositRepository`;
  the read side (`GetAllTimeDeposits`) returns a read model through `TimeDepositQueryRepository`.
- **Multiple replicas:** the balance update reads with `SELECT … FOR UPDATE` (ordered by id) and calculates and
  saves in **one transaction**, so concurrent calls are serialized and no update is lost.
- **No N+1:** `GET` loads deposits and withdrawals with **one `LEFT JOIN`**; the flat rows are grouped while
  streaming. No relationships are mapped in persistence.
- **Schema:** Flyway migrations; README table and column names in Postgres snake_case
  (`timeDeposits.planType` → `time_deposits.plan_type`); money as `NUMERIC(19,2)`.

## Assumptions

The README leaves some points open; these are the choices made (also explained in code comments):

- **`days` is not incremented** by the update; only the balance changes (the original calculator never changed it).
- **Withdrawals do not reduce the balance** and do not affect interest; they are returned as data only.
- **`POST /update-balances` is not idempotent:** each call applies one more month of interest, so it is a `POST`.
  It takes no request body.
- **Money:** `BigDecimal` / `NUMERIC(19,2)` everywhere except the frozen domain `TimeDeposit`, which keeps `Double`.
  The API returns amounts with 2 decimals.
- **Plan types** are matched exactly and case-sensitively (`basic`, `student`, `premium`), as in the original code.
- **`TimeDeposit` moved** to `domain/model` (package change only; its constructor, getters and `setBalance` are
  unchanged).
- Invalid input and exception handling are out of scope, as stated in the task.

## Known limitations

Found by exploratory testing; deliberately not fixed in this scope:

- **Very large balances lose cents:** the domain `TimeDeposit` uses `Double` (its API is frozen), which is exact only
  up to about 15–16 significant digits. Balances below ~10¹³ are safe.
- **Update throughput:** balances are saved with one `UPDATE` per deposit; about 11 s for 50,000 deposits, with the
  rows locked meanwhile. A batched update would be much faster.
- **No data constraints:** the database accepts negative balances or days and unknown plan types (which earn no
  interest, or negative interest for a negative balance). CHECK constraints would reject them.
- One row that cannot be saved (e.g. numeric overflow) makes the whole update fail and roll back, so no balance
  is updated until it is fixed.

## AI-assisted development

### Tools and setup

| Tool | Role |
|---|---|
| **Claude Code** (CLI, model Claude Opus 5.5) | Main coding agent: design discussions, code and test generation, refactoring, running builds and the app |
| **IntelliJ IDEA** + its MCP server | IDE; [`../.mcp.json`](../.mcp.json) connects Claude Code to the IDE (`idea` MCP server) |
| [`CLAUDE.md`](CLAUDE.md) | Project rules for the agent: stack, architecture, package layout, persistence and concurrency rules, testing conventions, commands. Loaded automatically in every session |

No custom subagents, hooks or system prompts were used; all project-specific instructions live in `CLAUDE.md`.

### Reproduce the setup

1. Install [Claude Code](https://claude.com/claude-code) and open a terminal in `java/` (the project root for the
   agent), then run `claude`.
2. `CLAUDE.md` is picked up automatically, so the agent follows the same architecture and conventions.
3. Optional: open the repository in IntelliJ IDEA with its MCP server enabled; `.mcp.json` points Claude Code to it.

### How it was used

The workflow was deliberately **step by step, with the developer making every design decision**:

1. **Plan and ask before writing:** for each step the agent first asked clarifying questions with options and a
   recommendation (e.g. endpoint design, read model, locking strategy, how to group joined rows, strategy design),
   and the developer chose. Package structure and the overall architecture were set by the developer and reviewed
   with the agent.
2. **`CLAUDE.md` as a living spec:** after each decision, the agreed rules were written into `CLAUDE.md` (after the
   developer reviewed the proposed text), so later sessions follow them without repeating instructions.
3. **Verify, don't trust:** every step was checked by running it, not just compiling:
   - tests at every step, including Testcontainers against real Postgres;
   - the concurrency tests were proven meaningful by temporarily removing `FOR UPDATE` and watching them fail;
   - the calculator refactoring was compared with the original code on **2 million random inputs**
     (bit-identical results), on top of the 73 characterization tests;
   - exploratory "try to break it" testing of the running app (wrong methods, odd data, 20 parallel updates,
     50,000 deposits, database outage), which produced the [Known limitations](#known-limitations).

### Which parts were AI-assisted, and why

| Part | AI assistance | Why |
|---|---|---|
| Architecture, package structure, design choices | Discussed and reviewed with the agent; **decided by the developer** | Design ownership stays with the developer; the agent surfaced trade-offs and requirement conflicts |
| Production code (controller, handlers, ports, adapters, migrations, strategies) | **Generated by the agent** from the agreed design, reviewed by the developer | Fast, consistent implementation of decisions already made |
| Tests (unit, characterization, Testcontainers, contract) | **Generated by the agent**, expected values computed with the calculator's exact arithmetic | Broad edge-case coverage quickly, with expected values that are not hand-calculated guesses |
| Refactoring of `TimeDepositCalculator` | **Agent**, guarded by characterization tests and a differential test | Refactor safely with proof that behavior is unchanged |
| Exploratory testing, docs (`CLAUDE.md`, this README, OpenAPI annotations) | **Agent**, reviewed by the developer | Systematic checks and complete documentation |
