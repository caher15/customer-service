# Sellers System — Customer Management API

REST back end (no front end) for the **Customer Management** subdomain of Sellers System, a
route-sales platform where sellers visit stores (customers). Java 21 + Jakarta EE 11 on GlassFish 8,
MySQL 8 through JPA (EclipseLink).

- **Contract:** [`openapi.yaml`](openapi.yaml) (import it into Insomnia or Swagger Editor)
- **Diagrams:** [`docs/`](docs/README.md) (UML class diagram, ER diagram in Chen notation)
- **Spec:** [`main-spec.md`](main-spec.md) · **Decisions:** [`docs/DECISIONS.md`](docs/DECISIONS.md)
- **Test plan:** [`docs/insomnia-test-plan.md`](docs/insomnia-test-plan.md)

Base URL: `http://localhost:8080/sellers-api/api/v1`

## Endpoints

| Method | Path | Success | Purpose |
|---|---|---|---|
| GET | `/customers?status=&limit=&offset=` | 200 | List, paginated (`limit` 1–100, default 20), optional status filter |
| POST | `/customers` | 201 + `Location` | Create |
| GET | `/customers/{id}` | 200 | Get one (any status) |
| PUT | `/customers/{id}` | 200 | Replace name, phone, visitDays (active customers only) |
| DELETE | `/customers/{id}` | 204 | Soft delete → `INACTIVE` (active customers only) |
| GET | `/customers/{id}/no-sale-streak` | 200 | Longest run of consecutive visits without a sale |

Errors: `400` invalid parameter or body · `401` missing/wrong token · `404` no (active) customer ·
`409` phone already registered · `500` unexpected error. Every error has the same JSON body:

```json
{ "status": 404, "error": "Not Found", "message": "Customer 9999 not found", "timestamp": "2026-11-22T18:30:00Z" }
```

## Architecture

```
com.sellers.customers
├── api             REST layer: CustomerResource, DTOs, AuthFilter, CorsFilter, exception mappers
├── application     CustomerService (use cases, @Transactional)
├── domain          Customer, Visit, PhoneNumber, enums, NoSaleStreakCalculator, exceptions (no JAX-RS)
└── infrastructure  CustomerRepository, VisitRepository (JPA)
```

Dependencies point inward: `api → application → domain ← infrastructure`.
Walkthrough of every folder and the important code: [`docs/CODE-GUIDE.md`](docs/CODE-GUIDE.md).

| OOP pillar | Where to look |
|---|---|
| Encapsulation | `Customer`: private fields, no setters, rules inside `create` / `replaceDetails` / `deactivate` |
| Inheritance | `DomainException` → `InvalidCustomerDataException` → `InvalidPhoneNumberException`, … |
| Polymorphism | `DomainExceptionMapper` calls `httpStatus()`; each exception answers its own code |
| Composition | `Customer` has a `PhoneNumber` and a set of `VisitDay` |
| Abstraction | `NoSaleStreakCalculator.calculate(List<Visit>)` hides the algorithm |

**Algorithm (System Software Engineer role):** one pass over the visits sorted by date, with a
current and a best counter (same pattern as Codeforces 702A). The counter grows on `NO_SALE` and resets
on `SALE`. Time O(n), extra space O(1). Ties keep the earliest streak.
Full problem statement with examples: [`docs/no-sale-streak-problem.md`](docs/no-sale-streak-problem.md).

## Running it locally

### 1. Database (MySQL 8.0.16+)

[`Schema.sql`](Schema.sql) creates the `sellers_customers` database and its three tables.
**It drops the database first.** Run it as an admin user:

```bash
mysql -u root -p < Schema.sql
```

Create the application user (only DML rights) and load the demo data:

```sql
CREATE USER 'sellers_app'@'localhost' IDENTIFIED BY '<password>';
GRANT SELECT, INSERT, UPDATE, DELETE ON sellers_customers.* TO 'sellers_app'@'localhost';
```

The demo data (12 customers and their visits, see main-spec.md §9) was loaded manually and is not a
script in this repo. Customer 1 must have phone `3312345678` and visits S, N, N, S, N, N, N, S.

### 2. GlassFish datasource

The MySQL Connector/J jar must be in `glassfish/domains/domain1/lib`. Then:

```bash
asadmin create-jdbc-connection-pool \
  --datasourceclassname com.mysql.cj.jdbc.MysqlDataSource --restype javax.sql.DataSource \
  --property "ServerName=localhost:PortNumber=3306:DatabaseName=sellers_customers:User=sellers_app:Password=<password>:useSSL=false:allowPublicKeyRetrieval=true:serverTimezone=UTC" \
  SellersPool
asadmin create-jdbc-resource --connectionpoolid SellersPool jdbc/SellersDS
asadmin ping-connection-pool SellersPool
```

`persistence.xml` uses `jdbc/SellersDS` with schema generation set to `none`: the SQL script owns the schema.

### 3. Build, test and deploy

```powershell
.\mvnw.cmd clean test     # unit tests (domain + algorithm, no DB needed)
.\deploy.ps1              # builds target\sellers-api.war and deploys it to GlassFish
```

Check it: `GET http://localhost:8080/sellers-api/api/v1/ping` (with the token) answers `pong`.

### 4. API token

Every request needs `Authorization: Bearer <token>` (CORS preflight `OPTIONS` does not).
The server reads the token from the `API_TOKEN` environment variable, then from the JVM property
`-DAPI_TOKEN`. If neither is set it uses **`sellers-demo-token`** and logs a warning.

> Static API token for this project; in production this would be JWT / OAuth2.

To use another token: `asadmin create-system-properties API_TOKEN=<token>` and redeploy.

### 5. Test with Insomnia

Import `openapi.yaml` (Create → Import), set the Bearer token to `sellers-demo-token`, and follow
[`docs/insomnia-test-plan.md`](docs/insomnia-test-plan.md).
