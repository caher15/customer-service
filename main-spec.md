# main-spec.md — Customer Management API (Java / Jakarta EE)

> **Audience:** the AI coding agent that will implement this project.
> **Read this file first, then `docs/openapi.yaml` and `docs/diagrams/`.**
> When something is unclear, follow the order of authority in §2 and do not invent features.

---

## 1. Context

This is a **school final project** for a *Web Services* course (35% of the final grade, presented in English in **5 minutes**).

It is a small, didactic slice of a real system called **Sellers System**: a route-sales platform where sellers drive a van, visit stores (customers) and sell to them. The original system is a Django monolith designed with **Domain-Driven Design**. For this project we take **only the Customer Management subdomain** and re-implement it as a **pure REST back end** in **Java with Jakarta EE**. There is **no front end**. The API is tested with **Insomnia** and documented with **Swagger / OpenAPI**.

Keep it **simple and easy to explain**. Two entities, one CRUD, one algorithm. Readability beats cleverness.

### 1.1 Course requirements (rubric) — every item must be satisfied

| # | Requirement | How this project satisfies it |
|---|---|---|
| — | REST API with at least 5 web services: GET list, GET by id, POST, PUT/PATCH, DELETE | Full CRUD on `/customers` (§6) |
| 1 | All code (classes, methods, params) in **English** | Mandatory; also JSON fields and DB columns |
| 2 | Grab data from a **DB** | MySQL 8 through Jakarta Persistence (JPA) |
| 3 | Proper **OOP** | Rich domain model: behavior inside entities, value objects, enums, exception hierarchy (§5) |
| 4 | **Resource-Oriented Design** | Nouns in paths, HTTP methods as verbs, sub-resource for the algorithm |
| 5 | Documented (**YAML**) | `docs/openapi.yaml` (already written — it is the contract) |
| 6 | Documented (**diagrams**) | `docs/diagrams/` (already written) |
| 7 | Handling of **HTTP codes** 2XX / 4XX / 5XX | Exact table in §7 |
| 8 | **Professional context** (chosen role) | Role: **System Software Engineer** → greedy algorithm "longest no-sale streak", O(n) (§8) |

---

## 2. Sources of truth (order of authority)

1. **`docs/openapi.yaml`** — the API contract. Paths, parameters, request/response bodies, status codes and error bodies **must match it exactly**.
2. **This file (`main-spec.md`)** — business rules, architecture, implementation decisions.
3. **`docs/diagrams/class-diagram.mmd`** (simple UML) and **`docs/diagrams/er-diagram-chen.*`** (ER, Chen notation) — the domain and data model to implement.
4. `docs/diagrams/class-diagram-detailed.*` — **reference only. Do NOT implement** the extra fields shown there (`businessType`, `latitude`, `route`, etc.). It is kept for a possible future version.

If you find a contradiction between 1 and 3, the YAML wins; write the discrepancy in `docs/DECISIONS.md` instead of silently changing the YAML or the diagrams. **Do not modify `docs/openapi.yaml` or `docs/diagrams/`** unless a real bug in them blocks the implementation.

---

## 3. Scope

### In scope
- `Customer` CRUD: list (paginated, filter by status), get by id, create, replace (PUT), soft delete.
- `Visit` entity, **read-only**, loaded by a seed SQL script (no endpoints to create visits).
- `GET /customers/{id}/no-sale-streak` (the algorithm, §8).
- Static Bearer token authentication (401).
- Uniform JSON error format for all 4XX/5XX.
- MySQL schema + seed scripts, unit tests, README with run instructions.

### Out of scope — do NOT build
- Routes, route assignment, sellers, users, login/JWT, roles.
- Products, sales lines, prices, money totals/reports (a "total purchases with `long`" endpoint may come later — not now).
- Endpoints to create/update visits.
- Front end of any kind, Swagger UI hosting, Docker (optional, only if trivial).
- Any other algorithm (top-k, duplicates, route optimization).

---

## 4. Tech stack

| Concern | Choice |
|---|---|
| Language | Java **17** (or 21) |
| Platform | **Jakarta EE 10** (Web Profile is enough) |
| REST | Jakarta RESTful Web Services (JAX-RS) |
| Persistence | Jakarta Persistence (JPA) — **EclipseLink** (ships with GlassFish). Do not add Hibernate |
| DI | CDI (`@ApplicationScoped`, `@Inject`) |
| Validation | Jakarta Bean Validation |
| JSON | JSON-B (server default) |
| Database | **MySQL 8.0.16+** (needs `CHECK` support), charset `utf8mb4`, collation `utf8mb4_0900_ai_ci` |
| Build | Maven, packaging **WAR** named `sellers-api` |
| Server | **GlassFish** — already installed, running and used by the developer's existing Jakarta project in VS Code. **Use the same GlassFish and Jakarta EE versions as that working project** (copy its `pom.xml` dependency setup: `jakarta.jakartaee-api` with `provided` scope). Do not change server or platform version |
| Deployment | The existing PowerShell script **`deploy.ps1`** builds and deploys to GlassFish. Read it before using it; use it to deploy; **do not modify it** unless the developer asks |
| Tests | JUnit 5 (unit tests of domain + algorithm; no DB needed) |

**Base URL** (must match `servers` in the YAML): `http://localhost:8080/sellers-api/api/v1`
→ WAR context root `sellers-api`, `@ApplicationPath("/api/v1")`.

---

## 5. Architecture and OOP design

The project keeps the **DDD layering** of the original system, implemented with **OOP**. The grader must be able to see the four OOP pillars in the code (see §5.4).

### 5.1 Packages

```
com.sellers.customers
├── api                     ← REST layer (JAX-RS)
│   ├── CustomerResource            @Path("/customers")
│   ├── dto/                        CustomerRequest, CustomerResponse, CustomerPage,
│   │                               NoSaleStreakResponse, ErrorResponse, ValidationErrorResponse
│   ├── filter/AuthFilter           ContainerRequestFilter → 401
│   ├── filter/CorsFilter           allow Swagger Editor / browser testing
│   └── mapper/                     ExceptionMappers → 400 / 404 / 409 / 500
├── application             ← use cases, transactions
│   └── CustomerService             @ApplicationScoped, @Transactional
├── domain                  ← pure business model, no JAX-RS imports
│   ├── Customer                    @Entity (aggregate root)
│   ├── Visit                       @Entity
│   ├── PhoneNumber                 value object (@Embeddable)
│   ├── VisitDay, VisitOutcome, CustomerStatus   enums
│   ├── NoSaleStreak                value object (result of the algorithm)
│   ├── NoSaleStreakCalculator      the greedy algorithm (§8)
│   └── exception/                  DomainException hierarchy (§5.3)
└── infrastructure          ← JPA repositories
    ├── CustomerRepository
    └── VisitRepository
```

Dependency direction: `api → application → domain ← infrastructure`. The `domain` package must not import anything from `api` or JAX-RS.

The resource layer **only** translates HTTP ↔ objects. The service orchestrates (load → call domain method → save). **Business rules live in the domain objects.** Avoid an anemic model: no public setters on entities.

### 5.2 Domain model

**`Customer`** (entity, table `customer`)

| Field | Java type | Column | Notes |
|---|---|---|---|
| id | `Long` | `id BIGINT PK AUTO_INCREMENT` | |
| name | `String` | `name VARCHAR(150) NOT NULL` | trimmed, 1–150 chars |
| phone | `PhoneNumber` | `phone VARCHAR(10) NOT NULL UNIQUE` | value object, see below |
| visitDays | `Set<VisitDay>` | table `customer_visit_day` | `@ElementCollection(fetch = EAGER)`, `@Enumerated(STRING)`, at least 1 |
| status | `CustomerStatus` | `status VARCHAR(10) NOT NULL` | `@Enumerated(STRING)`, starts `ACTIVE` |
| createdAt | `Instant` | `created_at DATETIME(6) NOT NULL` | set by the server, UTC |
| visits | `List<Visit>` | — | `@OneToMany(mappedBy = "customer")`, lazy, not exposed in JSON |

Behavior (public methods):
- `static Customer create(String name, PhoneNumber phone, Set<VisitDay> visitDays)` — validates and returns an `ACTIVE` customer.
- `void replaceDetails(String name, PhoneNumber phone, Set<VisitDay> visitDays)` — PUT semantics; same validations.
- `void deactivate()` — `ACTIVE → INACTIVE`.
- `boolean isActive()`.
- Getters only. JPA needs a `protected` no-arg constructor — that is the only non-validating constructor.

**`Visit`** (entity, table `visit`, read-only in this project)

| Field | Java type | Column |
|---|---|---|
| id | `Long` | `id BIGINT PK AUTO_INCREMENT` |
| customer | `Customer` | `customer_id BIGINT NOT NULL FK → customer(id)` (`@ManyToOne(fetch = LAZY)`) |
| visitDate | `LocalDate` | `visit_date DATE NOT NULL` |
| outcome | `VisitOutcome` | `outcome VARCHAR(10) NOT NULL` (`SALE` \| `NO_SALE`) |
| amount | `BigDecimal` | `amount DECIMAL(10,2) NOT NULL DEFAULT 0` — 0 when `NO_SALE` |

Method: `boolean isSale()`. Index on `(customer_id, visit_date)`.

**`PhoneNumber`** (value object, `@Embeddable`, single column `phone`)
- Constructor receives the raw string, keeps **digits only**, requires **at least 10 digits**, stores the **last 10**. `"33 1234-5678"` and `"(33)1234 5678"` both become `"3312345678"`.
- Immutable (`final` field, no setters), `equals`/`hashCode` by value.
- Invalid input → `InvalidPhoneNumberException` (→ 400).

**Enums**: `VisitDay { MON, TUE, WED, THU, FRI, SAT }` (no Sunday — there is no route on Sundays), `VisitOutcome { SALE, NO_SALE }`, `CustomerStatus { ACTIVE, INACTIVE }`. Always persisted as `STRING`, never ordinal.

**`NoSaleStreak`** (value object): `int length`, `LocalDate from`, `LocalDate to` (`from`/`to` null when length is 0). Static factory `NoSaleStreak.none()`.

Entity vs enum vs value object is a talking point of the presentation; keep the distinction clean in code.

### 5.3 Exception hierarchy (polymorphism)

```
RuntimeException
└── DomainException (abstract)             + abstract int httpStatus()
    ├── InvalidCustomerDataException        400
    │   └── InvalidPhoneNumberException     400
    ├── CustomerNotFoundException           404
    └── DuplicatePhoneException             409
```

One `DomainExceptionMapper` turns **any** `DomainException` into `ErrorResponse` by calling `httpStatus()` (polymorphism — no `instanceof` chains). Separate mappers handle framework exceptions (§7.2).

### 5.4 Where each OOP pillar is visible (keep these; they are shown in the presentation)

- **Encapsulation:** private fields, no setters, rules inside `Customer.create/replaceDetails/deactivate`.
- **Inheritance:** `DomainException` subclasses.
- **Polymorphism:** `httpStatus()` resolved per exception type in one mapper.
- **Composition:** `Customer` *has a* `PhoneNumber` and a set of `VisitDay`.
- **Abstraction:** `NoSaleStreakCalculator` hides the algorithm behind `calculate(List<Visit>)`.

---

## 6. Endpoints

Exactly the paths of `docs/openapi.yaml`:

| Method | Path | Success | Purpose |
|---|---|---|---|
| GET | `/customers?status=&limit=&offset=` | 200 `CustomerPage` | List, paginated, optional status filter |
| POST | `/customers` | 201 `CustomerResponse` + `Location` header | Create |
| GET | `/customers/{id}` | 200 `CustomerResponse` | Get one (any status) |
| PUT | `/customers/{id}` | 200 `CustomerResponse` | Replace name, phone, visitDays (active only) |
| DELETE | `/customers/{id}` | 204, no body | Soft delete → `INACTIVE` (active only) |
| GET | `/customers/{id}/no-sale-streak` | 200 `NoSaleStreakResponse` | Algorithm (§8), any status |

Behavior details:
- **List:** `limit` default 20 (1–100), `offset` default 0 (≥0), order by `id ASC`. `total` = count of rows matching the filter. No `status` → all customers.
- **POST/PUT body:** `{ "name": "...", "phone": "...", "visitDays": ["MON","THU"] }`. All three required. `id`, `status`, `createdAt` in the body are ignored.
- **Response `phone`** is the normalized 10-digit value. `visitDays` returned sorted MON→SAT.
- **`Location`** header on 201: absolute or context-relative URI of the new customer (`.../customers/{id}`).
- **Phone uniqueness** is global (DB `UNIQUE`): checked in the service before saving; also catch the DB constraint violation as a safety net → 409, never 500.
- **PUT/DELETE on an INACTIVE customer → 404** ("no active customer with that id"). This keeps DELETE within the required codes. GET and no-sale-streak still return inactive customers.
- **PUT** changing the phone to one used by *another* customer → 409. Keeping its own phone is not a conflict.

---

## 7. HTTP status codes

### 7.1 Required matrix (from the rubric — must be demonstrable in Insomnia)

| Operation | 2XX | 400 | 401 | 404 | 409 | 500 |
|---|---|---|---|---|---|---|
| GET list | 200 | ✔ | ✔ | — | — | ✔ |
| GET by id | 200 | ✔ | ✔ | ✔ | — | ✔ |
| POST | 201 | ✔ | ✔ | — | ✔ | ✔ |
| PUT | 200 | ✔ | ✔ | ✔ | ✔ (extra) | ✔ |
| DELETE | 204 | ✔ | ✔ | ✔ | — | ✔ |
| GET no-sale-streak | 200 | ✔ | ✔ | ✔ | — | ✔ |

**Evaluation order:** 401 → 400 → 404 → 409. (A request without token is 401 even if its id is invalid.)

### 7.2 What triggers each error

| Code | Triggers | Where it is produced |
|---|---|---|
| **400** | Path `id` not a positive integer (`abc`, `0`, `-3`); `limit` outside 1–100 or not a number; `offset` < 0 or not a number; `status` not `ACTIVE`/`INACTIVE`; malformed JSON; missing/blank `name`; `name` > 150; phone with < 10 digits; `visitDays` missing, empty, with duplicates, or with an unknown value (`"SUN"`) | Resource param parsing, Bean Validation, domain constructors, mappers |
| **401** | Missing `Authorization` header, not `Bearer`, or wrong token | `AuthFilter` (`@Provider`, `@PreMatching` or priority `AUTHENTICATION`) |
| **404** | No customer with that id; PUT/DELETE on an inactive customer | `CustomerNotFoundException` |
| **409** | Phone already registered to another customer | `DuplicatePhoneException` (+ DB constraint safety net) |
| **500** | Any unexpected exception | `ExceptionMapper<Throwable>`: log the stack trace server-side, return generic message |

**Important JAX-RS pitfalls — handle them explicitly:**
- If a path/query param is declared as `Long`/`int` and conversion fails, JAX-RS returns **404**, not 400. Receive `id`, `limit`, `offset` and `status` as **`String`** and parse them in a small helper that throws `InvalidCustomerDataException` (→ 400).
- An unknown enum value or broken JSON fails during JSON-B deserialization (`JsonbException` / `ProcessingException` / `BadRequestException`). Map those to **400** with a clear message, never let them become 500.
- Receive `visitDays` in the DTO as **`List<String>`**, not `Set<VisitDay>`, so duplicates and unknown values can be detected and reported (a `Set` would silently drop duplicates).
- Bean Validation failures (`ConstraintViolationException`) → 400 `ValidationErrorResponse` with one `violations[]` entry per field.
- `WebApplicationException` thrown by the framework (e.g. 405, 415) keeps its own status but uses the `ErrorResponse` body.

### 7.3 Error body (single format for every 4XX/5XX)

```json
{
  "status": 404,
  "error": "Not Found",
  "message": "Customer 9999 not found",
  "timestamp": "2026-11-22T18:30:00Z"
}
```

Validation errors add:

```json
"violations": [
  { "field": "visitDays", "message": "SUN is not a valid visit day" },
  { "field": "phone", "message": "phone must have at least 10 digits" }
]
```

Never return stack traces, SQL or class names to the client. `Content-Type: application/json` on every error.

### 7.4 Authentication

- Static token read from environment variable **`API_TOKEN`**; for local development fall back to `sellers-demo-token` and log a warning.
- Every endpoint requires `Authorization: Bearer <token>`.
- **CORS preflight (`OPTIONS`) must pass without a token**, so Swagger Editor in the browser can call `localhost`.
- `CorsFilter`: allow origin `*` (local school project), methods `GET, POST, PUT, DELETE, OPTIONS`, headers `Authorization, Content-Type`, expose `Location`.
- In the README note: *"Static API token for this project; in production this would be JWT / OAuth2."*

---

## 8. Professional context — System Software Engineer: longest no-sale streak

### 8.1 Business meaning
For one customer, find the **longest run of consecutive visits that ended without a sale** (`NO_SALE`) and the dates where it started and ended. A long streak means the store is being lost; the business wants to detect it.

### 8.2 Algorithm
Same pattern as **Codeforces 702A "Maximum Increase"**: one pass, a current counter and a best counter. In 702A the counter grows while `a[i] > a[i-1]` and resets to 1; here it grows on `NO_SALE` and **resets to 0** on `SALE` (a sale is not part of a no-sale streak).

- Input: the customer's visits **sorted by `visitDate` ascending** (the repository sorts with `ORDER BY visit_date, id`).
- Time **O(n)**, extra space **O(1)**. Greedy: keep the best streak seen so far.
- `int` is correct for the counter: the streak is bounded by the number of visits, far below `Integer.MAX_VALUE`. **No modulo** — the answer must be exact.
- Ties: keep the **first** (earliest) longest streak (strict `>` comparison).

Reference implementation (translate faithfully; it is the presentation's code slide):

```java
public final class NoSaleStreakCalculator {

    public NoSaleStreak calculate(List<Visit> visitsByDate) {
        int current = 0, best = 0;
        int currentStart = 0, bestStart = -1, bestEnd = -1;

        for (int i = 0; i < visitsByDate.size(); i++) {
            if (visitsByDate.get(i).isSale()) {
                current = 0;                       // a sale breaks the streak
            } else {
                if (current == 0) currentStart = i; // a new streak begins
                current++;
                if (current > best) {              // greedy: keep the best
                    best = current;
                    bestStart = currentStart;
                    bestEnd = i;
                }
            }
        }
        if (best == 0) return NoSaleStreak.none();
        return new NoSaleStreak(best,
                visitsByDate.get(bestStart).getVisitDate(),
                visitsByDate.get(bestEnd).getVisitDate());
    }
}
```

### 8.3 Endpoint
`GET /customers/{id}/no-sale-streak` → `200 { "customerId": 15, "longestStreak": 3, "from": "2026-11-16", "to": "2026-11-23" }`.
No `NO_SALE` visits, or no visits at all → `longestStreak: 0`, `from: null`, `to: null`. Unknown customer → 404. Invalid id → 400.

### 8.4 Required unit tests (JUnit 5, no DB)
| Case | Visits (in date order) | Expected |
|---|---|---|
| Example | S, N, N, S, N, N, N, S | 3, dates of visits 5 and 7 |
| Empty | — | 0, null, null |
| All sales | S, S, S | 0 |
| All no-sale | N, N, N, N | 4, first and last date |
| Streak at the end | S, N, N | 2 |
| Tie | N, N, S, N, N | 2, the **first** streak |

Also unit-test `PhoneNumber` (normalization, < 10 digits, equality) and `Customer` rules (empty visit days, deactivate).

---

## 9. Database

Provide two scripts in `src/main/resources/db/` (also usable manually from MySQL Workbench):

**`schema.sql`** — database `sellers_customers`, the three tables of the ER diagram:
- `customer` (id, name, phone UNIQUE, status, created_at)
- `customer_visit_day` (customer_id FK, visit_day; **PK (customer_id, visit_day)**; `CHECK (visit_day IN ('MON','TUE','WED','THU','FRI','SAT'))`)
- `visit` (id, customer_id FK, visit_date, outcome, amount; `CHECK (outcome IN ('SALE','NO_SALE'))`; index `(customer_id, visit_date)`)
- `CHECK (status IN ('ACTIVE','INACTIVE'))` on customer.

JPA schema generation must be **`none`** (the SQL scripts own the schema), so the ER diagram and the real DB never drift.

**`seed.sql`** — deterministic demo data, chosen so every demo case has a known answer:

| id | name | Status | Visits | Expected streak |
|---|---|---|---|---|
| 1 | Abarrotes Lupita | ACTIVE | S, N, N, S, N, N, N, S (Nov 2026, Mon/Thu) | 3 (2026-11-16 → 2026-11-23) |
| 2 | Cremería La Vaquita | ACTIVE | all SALE | 0 |
| 3 | Carnicería Don Pepe | ACTIVE | none | 0 |
| 4 | Abarrotes El Sol | INACTIVE | a few | any (shows GET of an inactive customer and DELETE → 404) |
| 5–12 | filler customers | ACTIVE | mixed | — (so pagination has something to page) |

Use realistic Guadalajara-style names and 10-digit phones starting with `33`. Customer 1's phone must be `3312345678` (used in the 409 demo). Spanish customer *names* are data, not code — that is fine.

Datasource (GlassFish): JDBC connection pool `SellersPool` (MySQL Connector/J, `com.mysql.cj.jdbc.MysqlDataSource`, database `sellers_customers`) and JDBC resource **`jdbc/SellersDS`**. `persistence.xml` uses `<jta-data-source>jdbc/SellersDS</jta-data-source>` and `eclipselink.ddl-generation = none`.
- Before creating anything, check what exists: `asadmin list-jdbc-connection-pools` and `asadmin list-jdbc-resources`. If the existing project already has a working MySQL pool, reuse its settings (host, port, user, driver jar location) for the new one.
- The MySQL Connector/J jar must be in GlassFish's `domains/<domain>/lib` (it probably already is, because the existing project connects to a DB). Check before copying anything.
- Create them with `asadmin create-jdbc-connection-pool` / `create-jdbc-resource` and verify with `asadmin ping-connection-pool SellersPool`.
- **Never write the DB password in the repo**; ask the developer for it or read it from the existing pool configuration. Document the exact `asadmin` commands (with a placeholder password) in the README.

---

## 10. Deliverables in the repo

```
/
├── main-spec.md                 (this file)
├── README.md                    how to: create DB, run scripts, configure datasource,
│                                build (mvn clean package), deploy, set API_TOKEN, test
├── pom.xml
├── docs/
│   ├── openapi.yaml             (existing — contract)
│   ├── diagrams/                (existing)
│   ├── DECISIONS.md             short log of any decision not covered here
│   └── insomnia-test-plan.md    table of requests + expected codes (§11)
└── src/
    ├── main/java/com/sellers/customers/...
    ├── main/resources/META-INF/persistence.xml
    ├── main/resources/db/schema.sql, seed.sql
    └── test/java/...            JUnit 5 tests (§8.4)
```

Insomnia can import `docs/openapi.yaml` directly; no Insomnia export file is required.

---

## 11. Acceptance checklist (the demo script)

With the server running and seed loaded, every row must behave exactly like this:

| # | Request | Expected |
|---|---|---|
| 1 | `GET /customers` without token | 401 |
| 2 | `GET /customers?limit=5&offset=0` | 200, 5 items, `total` = all customers |
| 3 | `GET /customers?limit=0` | 400 |
| 4 | `GET /customers?status=DELETED` | 400 |
| 5 | `GET /customers/1` | 200, Abarrotes Lupita |
| 6 | `GET /customers/abc` | 400 |
| 7 | `GET /customers/9999` | 404 |
| 8 | `POST /customers` valid body, new phone | 201 + `Location` |
| 9 | `POST /customers` with `"visitDays": ["SUN"]` | 400 with `violations` |
| 10 | `POST /customers` with phone `"33 1234 5678"` | 409 (normalizes to customer 1's phone) |
| 11 | `PUT /customers/1` valid body | 200 |
| 12 | `PUT /customers/9999` | 404 |
| 13 | `PUT /customers/1` with `"name": ""` | 400 |
| 14 | `DELETE /customers/{id of row 8}` | 204 |
| 15 | `DELETE /customers/4` (already inactive) | 404 |
| 16 | `GET /customers/1/no-sale-streak` | 200, `longestStreak: 3`, `2026-11-16` → `2026-11-23` |
| 17 | `GET /customers/3/no-sale-streak` | 200, `longestStreak: 0`, nulls |
| 18 | Any unexpected failure (e.g. DB stopped) | 500 with generic `ErrorResponse`, no stack trace |

Plus: `mvn clean package` passes, all unit tests green, Swagger Editor loads `docs/openapi.yaml` without errors.

---

## 12. Coding rules

- **Everything in English**: classes, methods, parameters, variables, JSON fields, DB columns, log messages, comments.
- Small classes, meaningful names, no dead code, no Lombok (the OOP must be visible).
- Constructor/factory validation in the domain; Bean Validation on DTOs for shape (required, lengths).
- `@Transactional` on service methods that write.
- Use `Instant`/`LocalDate` (`java.time`), `BigDecimal` for money, never `double`.
- No `System.out`; use `java.util.logging` or the server's logger.
- Comment the **why** in the few places that matter (algorithm, soft delete, String path params). Do not narrate obvious code.
- Commit in small steps with clear messages.

## 13. Suggested build order

1. Maven project + `persistence.xml` + `@ApplicationPath` + a ping that returns 200.
2. Run `schema.sql` / `seed.sql` (ask the developer before running them: `schema.sql` drops the database), create the GlassFish pool + resource, `ping-connection-pool`, deploy with `deploy.ps1`, verify the ping endpoint.
3. Domain: enums, `PhoneNumber`, `Customer`, `Visit`, exceptions + unit tests.
4. Repositories + `CustomerService`.
5. `CustomerResource` CRUD + DTOs.
6. Exception mappers, `AuthFilter`, `CorsFilter` — walk the §11 checklist.
7. `NoSaleStreakCalculator` + tests + endpoint.
8. README, `docs/insomnia-test-plan.md`, `docs/DECISIONS.md`.
