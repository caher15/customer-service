# Code guide

How the code is organized and why. Read this together with the source: each section names the file
and explains the parts that matter.

- [1. Folder structure](#1-folder-structure)
- [2. How a request flows through the layers](#2-how-a-request-flows-through-the-layers)
- [3. `domain`: the business model](#3-domain-the-business-model)
- [4. `application`: the use cases](#4-application-the-use-cases)
- [5. `infrastructure`: the database access](#5-infrastructure-the-database-access)
- [6. `api`: the REST layer](#6-api-the-rest-layer)
- [7. Configuration files](#7-configuration-files)
- [8. Tests](#8-tests)

---

## 1. Folder structure

```
customer-service/
├── main-spec.md                 Project specification (rules, scope, checklist)
├── openapi.yaml                 API contract: paths, bodies, status codes (Swagger / Insomnia)
├── Schema.sql                   Creates the MySQL database and its 3 tables
├── README.md                    How to set up, build, deploy and test
├── pom.xml                      Maven build: Jakarta EE API (provided by GlassFish) + JUnit 5
├── deploy.ps1                   Builds the WAR and deploys it to GlassFish
├── mvnw, mvnw.cmd, .mvn/        Maven wrapper: builds without installing Maven
├── docs/                        Diagrams, decisions, test plan, algorithm statement, this guide
└── src/
    ├── main/
    │   ├── java/com/sellers/customers/
    │   │   ├── api/             REST layer (HTTP in, JSON out)
    │   │   │   ├── dto/         Request and response bodies
    │   │   │   ├── filter/      Code that runs on every request: token check, CORS headers
    │   │   │   └── mapper/      Turn exceptions into HTTP error responses
    │   │   ├── application/     Use cases (CustomerService), transactions
    │   │   ├── domain/          Business model: entities, value objects, enums, the algorithm
    │   │   │   └── exception/   Business errors, each one knows its HTTP status
    │   │   └── infrastructure/  Repositories: JPA queries against MySQL
    │   └── resources/META-INF/
    │       └── persistence.xml  Connects JPA to the GlassFish datasource
    └── test/java/com/sellers/customers/domain/
                                 JUnit 5 tests of the domain and the algorithm (no DB needed)
```

### Why four layers?

The original Sellers System uses **Domain-Driven Design**, and this project keeps its layering:

| Layer | Contains | Knows about |
|---|---|---|
| `api` | HTTP: paths, status codes, JSON | `application`, `domain` |
| `application` | Use cases: "create a customer", "deactivate a customer" | `domain`, `infrastructure` |
| `domain` | Business rules: what a valid customer is, the streak algorithm | nothing else (only JPA annotations) |
| `infrastructure` | How to read and write the database | `domain` |

The dependencies point **inward**: `api → application → domain ← infrastructure`. The `domain` never
imports JAX-RS. That means the business rules can be tested with plain JUnit, without a server or a
database, and they would not change if the API moved from REST to something else.

---

## 2. How a request flows through the layers

Example: `POST /customers` with `{"name":"Tienda","phone":"33 9999 0000","visitDays":["MON"]}`

1. **`AuthFilter`** checks the `Authorization: Bearer …` header. A wrong or missing token stops the
   request here with **401**.
2. **JAX-RS** matches the path to `CustomerResource.create`. JSON-B converts the JSON into a
   `CustomerRequest`.
3. **Bean Validation** checks the `CustomerRequest` annotations (`@NotBlank`, `@Pattern`, …). A failure
   becomes **400** with a `violations` list.
4. **`CustomerResource`** builds domain objects: `new PhoneNumber("33 9999 0000")` normalizes the phone
   to `3399990000`. Then it calls the service.
5. **`CustomerService.create`** checks that no other customer uses the phone (otherwise **409**), calls
   `Customer.create(...)` and saves the customer through the repository, all in one transaction.
6. **`CustomerRepository.save`** runs the `INSERT`.
7. Back in the resource, the `Customer` becomes a `CustomerResponse` and is returned as **201** with a
   `Location` header.
8. **`CorsFilter`** adds the CORS headers to the response.

If any step throws an exception, an **exception mapper** turns it into the JSON error body (§6.3).

---

## 3. `domain`: the business model

This is where the business rules live. The entities are not "data bags": they protect their own rules.

### `Customer.java`: the aggregate root

`Customer` is the main entity. Everything about a customer goes through it.

- **No setters (encapsulation).** The fields are `private`, and the only way to change them is
  through the business methods `create`, `replaceDetails` and `deactivate`. Those methods always
  validate first, so a `Customer` object can never be in an invalid state.
- **`protected Customer()`**: JPA needs an empty constructor to build objects from database rows. It
  is `protected` so the rest of the code cannot use it and has to go through `create(...)`.
- **`create(...)`** is a static factory method. It validates the data, sets the status to `ACTIVE`
  and sets `createdAt`. The date is truncated to microseconds because the column is `DATETIME(6)`
  (6 decimals): the value returned to the client is then the same as the value stored.
- **`replaceDetails(...)`** follows PUT semantics: name, phone and visit days are replaced together,
  with the same rules as `create` (both call the private `applyDetails`).
- **`deactivate()`** is a **soft delete**. The row is never removed, because the customer's visits
  must keep their history. It only changes the status to `INACTIVE`.
- **`visits`** (`@OneToMany`) maps the 1:N relationship of the ER diagram (a customer receives many
  visits). It is lazy and never sent in the JSON.
- **`getVisitDays()`** returns a read-only copy sorted MON → SAT. The sort comes for free from the
  enum order, and the copy keeps outside code from changing the customer's days.

### `PhoneNumber.java`: a value object

A phone number has no identity of its own: two phone numbers with the same digits are the same phone.
That is a **value object**.

- It is a Java **record**: immutable, with `equals`/`hashCode` by value generated automatically.
- It is `@Embeddable`, so it is stored as the `phone` column of the `customer` table, not as its own table.
- The constructor **normalizes**: it keeps only digits and then the **last 10**. `"33 1234-5678"`,
  `"(33)1234 5678"` and `"+52 33 1234 5678"` all become `"3312345678"`, which drops the `+52`
  country code. Fewer than 10 digits throws `InvalidPhoneNumberException` (400).

Because the phone is always normalized, the uniqueness check works across formats. That is why
checklist row 10 (`"33 1234 5678"`) gets **409**: it is customer 1's phone.

### `Visit.java`: the visit entity

A seller's visit to a customer: date, outcome (`SALE` / `NO_SALE`) and amount.

- It is **read-only** in this project. Visits come from the seed data, and there is no endpoint to
  create them.
- **`protected Visit()`** exists for JPA, as in `Customer`.
- The public constructor is there so the unit tests can build visits without a database. A
  `NO_SALE` visit always gets amount `0`, which mirrors the database `CHECK` constraint.
- `amount` is a `BigDecimal`, never a `double`: money must be exact.

### Enums: `VisitDay`, `VisitOutcome`, `CustomerStatus`

Fixed sets of values. `VisitDay` has **no Sunday**, because there are no routes on Sundays. They are
stored as text (`@Enumerated(STRING)`), never as numbers, so the database stays readable and adding
a value never breaks existing rows.

### Entity vs value object vs enum

| Kind | Example | Has identity (id)? | Changes? |
|---|---|---|---|
| Entity | `Customer`, `Visit` | Yes | Yes, through its methods |
| Value object | `PhoneNumber`, `NoSaleStreak` | No, equal when values are equal | No, immutable |
| Enum | `VisitDay` | No | No, a fixed list |

### `NoSaleStreak.java` and `NoSaleStreakCalculator.java`: the algorithm

`NoSaleStreak` is the **result** value object: `length`, plus the `from` and `to` dates of the first
and last visit of the streak. `NoSaleStreak.none()` is the empty result (0, `null`, `null`).

`NoSaleStreakCalculator.calculate(visitsByDate)` receives the customer's visits **already sorted by
date, oldest first**, and finds the longest run of consecutive `NO_SALE` visits. The full problem
statement with examples is in [`no-sale-streak-problem.md`](no-sale-streak-problem.md).

It is a **greedy single pass**, the same pattern as Codeforces 702A:

```java
if (visit.isSale()) {
    current = 0;                         // a sale breaks the streak
} else {
    if (current == 0) currentStart = i;  // a new streak begins here
    current++;
    if (current > best) { ... }          // keep the best streak seen so far
}
```

- `current` is the length of the streak that ends at the current visit; `best` is the longest seen
  so far.
- The strict `>` means a later streak of the same length does **not** replace the stored one, so
  **ties keep the earliest** streak.
- **Time O(n)** (one pass), **extra memory O(1)** (a few `int` variables).
- An `int` is enough because a streak can never be longer than the number of visits.

### `exception/`: business errors (inheritance and polymorphism)

```
RuntimeException
└── DomainException (abstract)          httpStatus()
    ├── InvalidCustomerDataException     400
    │   └── InvalidPhoneNumberException  400 (inherited)
    ├── CustomerNotFoundException        404
    └── DuplicatePhoneException          409
```

Each exception answers its own HTTP status by overriding `httpStatus()`. The domain only returns an
`int`, so it still does not depend on JAX-RS.

`DuplicatePhoneException` has two constructors. The normal one names the owner ("already registered
to customer 1"). The second one is used by the database safety net (§4), where the owner is not known.

---

## 4. `application`: the use cases

### `CustomerService.java`

The service **orchestrates**: it loads data, calls the domain, and saves. It contains no business
rules of its own; those stay in `Customer` and `PhoneNumber`.

- **`@Transactional`** on the methods that write (`create`, `update`, `deactivate`). Everything in the
  method commits together or is rolled back together.
- **`getById`** returns customers of **any** status: an inactive customer can still be read.
- **`getActive`** is used by PUT and DELETE. An inactive customer counts as "not found", so you get
  **404** ("there is no active customer with that id").
- **`ensurePhoneIsFree`** answers **409** if another customer has the phone. A customer that keeps its
  own phone on PUT is not a conflict.
- **`saveCatchingDuplicate`** is the **safety net**. If two requests try to register the same phone at
  the same moment, both can pass `ensurePhoneIsFree`. The database `UNIQUE` constraint then rejects
  the second one, and this method turns that error into **409** instead of a 500.
- **`getNoSaleStreak`** checks that the customer exists (404 otherwise), loads its visits in date order
  and passes them to the calculator. It works for inactive customers too, because their history still
  exists.

---

## 5. `infrastructure`: the database access

The repositories are the only classes that talk to the database (through JPA's `EntityManager`).

### `CustomerRepository.java`

- **`findAll(status, limit, offset)`**: one page of customers ordered by id. A `null` status means
  "all customers": the `WHERE` clause is only added when a status is given.
- **`count(status)`**: the `total` of the page, with the same filter.
- **`findIdByPhone(phone)`**: the id of the customer that owns a phone, if any. The service uses it for
  the 409 check.
- **`save(customer)`**: inserts a new customer or updates an existing one, then calls **`flush()`**.
  Flushing sends the SQL immediately, so a `UNIQUE` violation happens **inside** the service method,
  where it can be caught. Without it, the error would only appear at commit time, after the method
  has finished.

### `VisitRepository.java`

- **`findByCustomerOrderByDate(customerId)`** returns the visits ordered by `visit_date` (then `id`).
  The algorithm depends on this order. The `(customer_id, visit_date)` index in `Schema.sql` makes
  this query fast.

---

## 6. `api`: the REST layer

### 6.1 Resources

**`RestApplication.java`**: `@ApplicationPath("/api/v1")` sets the base path of every endpoint.
Together with the WAR name, the full base URL is `http://localhost:8080/sellers-api/api/v1`.

**`CustomerResource.java`**: the `/customers` endpoints. It **only translates HTTP into objects and
back**; there are no business rules here.

- `@Produces` and `@Consumes(JSON)`: every endpoint reads and writes JSON.
- **`/{id}/no-sale-streak`** is a **sub-resource**: a metric computed from one customer's visits. It
  keeps the resource-oriented design: nouns in the path, the HTTP method as the verb.
- `create` returns **201** with a `Location` header pointing to the new customer.

**`PingResource.java`**: `GET /ping` answers `pong`. It is only used to check that a deployment works,
and it is not part of the `openapi.yaml` contract.

**`RequestParams.java`**: parses `id`, `limit`, `offset` and `status`.

- **Why they arrive as `String`:** if the resource declared `@PathParam("id") Long id`, JAX-RS would
  convert `"abc"` itself, fail, and answer **404**. The contract asks for **400**. So the resource
  receives a `String` and this class parses it, throwing `InvalidCustomerDataException` (400) with
  a clear message.
- A missing `status` returns `null`, which means "all customers". A missing `limit` defaults to 20, and
  a missing `offset` to 0.

### 6.2 DTOs (`api/dto/`)

DTOs (Data Transfer Objects) are the shapes of the JSON. They keep the entities out of the HTTP layer,
so the API can never accidentally expose `visits` or let a client set `id` or `status`.

**`CustomerRequest.java`**: the body of POST and PUT.

- **Two levels of validation.** Bean Validation annotations here check the **shape** (required,
  length, allowed values). The domain checks the **business rules** (phone digits).
- **`visitDays` is a `List<String>`, not a `Set<VisitDay>`.** With an enum, `"SUN"` would fail inside
  JSON parsing with an unclear error. With a `Set`, a duplicate `["MON","MON"]` would be silently
  dropped. A `List<String>` lets `@Pattern` report `"SUN is not a valid visit day"`, and lets
  `toVisitDays()` detect duplicates.
- **`toVisitDays()`** runs after Bean Validation, so every value is already a valid day name. It
  converts them to `VisitDay` and rejects duplicates (400).

**`CustomerResponse.java`** and **`CustomerPage.java`**: records for the JSON output. `CustomerResponse.from(customer)`
converts an entity into the response. `@JsonbPropertyOrder` fixes the order of the JSON fields
(by default JSON-B sorts them alphabetically).

**`NoSaleStreakResponse.java`**: `@JsonbNillable` makes `"from": null, "to": null` appear in the JSON
when there is no streak. Without it, JSON-B would leave the fields out, and the contract says they
are present and `null`.

**`ErrorResponse.java`**: the **single error format** for every 4XX and 5XX response:
`status`, `error`, `message`, `timestamp`. `toResponse()` wraps it in a JSON HTTP response with the
same status, so every mapper builds errors the same way.

**`ValidationErrorResponse.java`**: `ErrorResponse` plus a `violations` list (one entry per invalid
field). It **extends** `ErrorResponse`, mirroring the `allOf` inheritance in `openapi.yaml`.

### 6.3 Exception mappers (`api/mapper/`)

A JAX-RS `ExceptionMapper` catches an exception type and turns it into a response. JAX-RS always picks
the **most specific** mapper for the exception.

| Mapper | Catches | Answers |
|---|---|---|
| `DomainExceptionMapper` | Any `DomainException` | `httpStatus()` of the exception: 400 / 404 / 409 |
| `ValidationExceptionMapper` | Bean Validation failures | 400 + `violations` |
| `MalformedJsonMapper` | Broken JSON or a wrong field type while reading the body | 400 |
| `WebApplicationExceptionMapper` | Errors raised by JAX-RS itself: unknown path (404), wrong method (405), wrong content type (415) | Their own status, in our error format |
| `GenericExceptionMapper` | Anything else (`Throwable`) | 500; the details are logged on the server, never sent to the client |

- **`DomainExceptionMapper` is the polymorphism example.** It has one line:
  `new ErrorResponse(exception.httpStatus(), …)`. There is no `if (e instanceof …)` chain; each
  exception class decides its own status.
- **`ValidationExceptionMapper.fieldName`** cleans up the field name. Bean Validation reports a path
  like `create.body.visitDays[0].<list element>`, and the mapper takes the first property name
  (`visitDays`). If there is no property (the whole body is missing), the field is `body`.
- **`MalformedJsonMapper`** returns 400 because a broken body is the client's fault, not a server error.

### 6.4 Filters (`api/filter/`)

Filters run on **every** request or response, before or after the resource.

**`AuthFilter.java`**: the static Bearer token check.

- This is a static token for a school project; in production it would be JWT / OAuth2.
- **`@PreMatching`** makes it run **before** JAX-RS matches the path. That is why a request without a
  token is **401** even when its id is invalid or its path does not exist, which matches the
  evaluation order 401 → 400 → 404 → 409.
- **`OPTIONS` requests pass without a token.** Browsers send this "preflight" request automatically
  before a cross-origin call, and it never carries the token.
- The token comes from the `API_TOKEN` environment variable, then the `-DAPI_TOKEN` JVM property. If
  neither is set it falls back to `sellers-demo-token` and logs a warning.

**`CorsFilter.java`**: adds the CORS headers to every response, so **Swagger Editor** (a web page
running in the browser) can call the API on `localhost`. `Allow-Origin: *` is fine for a local school
project but too open for production. `Expose-Headers: Location` lets the browser read the URL of a
newly created customer.

---

## 7. Configuration files

### `persistence.xml`

- **`<jta-data-source>jdbc/SellersDS</jta-data-source>`**: JPA does not connect to MySQL directly. It
  uses the GlassFish JDBC resource `jdbc/SellersDS`, which points to the connection pool `SellersPool`,
  which connects to the MySQL database `sellers_customers`. The database user and password live in
  GlassFish, not in the code.
- **Schema generation `none`**: `Schema.sql` owns the schema, and JPA never creates or alters tables.
  That keeps the ER diagram and the real database from drifting apart.
- **`<class>` list**: the entities and the embeddable that JPA manages.

### `pom.xml`

`jakarta.jakartaee-api` has scope **`provided`**: GlassFish already contains JAX-RS, JPA (EclipseLink),
CDI, Bean Validation and JSON-B, so they are not packed into the WAR. `<finalName>sellers-api</finalName>`
names the WAR, and GlassFish uses that name as the context root (`/sellers-api`).

---

## 8. Tests

`src/test/java/com/sellers/customers/domain/`. These are plain JUnit 5 tests: no server, no database.
Run them with `.\mvnw.cmd clean test`.

| Test class | What it checks |
|---|---|
| `PhoneNumberTest` | Normalization, keeping the last 10 digits, fewer than 10 digits rejected, equality by value |
| `CustomerTest` | Starts `ACTIVE`, trims the name, sorts days, rejects empty days / blank or long names, `replaceDetails`, `deactivate` |
| `NoSaleStreakCalculatorTest` | The six cases of main-spec.md §8.4: example, empty, all sales, all no-sales, streak at the end, tie keeps the first |

In `NoSaleStreakCalculatorTest`, the helper `visits("SNNSNNNS")` builds a list of visits from a string
(`S` = sale, `N` = no sale), one day apart. That makes each test one readable line.
