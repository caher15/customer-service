# Decisions

Short log of choices not covered by `main-spec.md`, and of differences between the spec and the repo.

## Platform and build

1. **Jakarta EE 11 / GlassFish 8.0.4 / Java 21 (spec §4 says EE 10, Java 17 or 21).** §4 also says to use
   the same versions as the developer's working project, which uses `jakarta.jakartaee-api 11.0.0`
   on GlassFish 8.0.4. That rule wins. The code uses only APIs that exist in both versions, except
   for the record embeddable in decision 5.
2. **WAR `sellers-api.war`, `deploy.ps1` updated.** The script deployed `target\customer-service.war`.
   The developer chose to update `deploy.ps1` (the `$war` and `$appUrl` lines) instead of keeping the old name.
3. **Maven wrapper.** `mvn` is not on the PATH of the development machine, so all commands use `mvnw.cmd`.
4. **`GET /ping` health check.** This endpoint is extra and not in `openapi.yaml`. Step 1 of the build
   order asks for a ping to verify a deployment. It needs the token like every other endpoint.

## Files that are not where the spec expects them

The developer asked to leave them as they are:

- `openapi.yaml` is at the repo root, not in `docs/`.
- `Schema.sql` is at the repo root, not in `src/main/resources/db/schema.sql`.
- The diagrams are directly in `docs/`, not in `docs/diagrams/`.
- **`seed.sql` is not in the repo.** The developer loaded the seed data straight into MySQL. It was
  checked against the §9 table: customer 1 S,N,N,S,N,N,N,S (streak 3, 2026-11-16 → 2026-11-23),
  customer 2 all sales, customer 3 no visits, customer 4 inactive, 5–12 filler.

## Domain

5. **`PhoneNumber` is a Java record used as `@Embeddable`** (supported since Jakarta Persistence 3.2).
   A record is immutable, and its `equals`/`hashCode` are by value, as §5.2 requires. It still
   normalizes in its constructor.
6. **`Customer.deactivate()` does not check the status.** The "PUT/DELETE on an inactive customer → 404"
   rule is in `CustomerService.getActive()`, because the answer is "not found", not a domain error.
   The detailed class diagram shows a `CustomerAlreadyInactiveException` (409), but that diagram is
   reference only and §6 asks for 404.
7. **`Visit` has a public constructor** (with `NO_SALE` amounts forced to 0, like the DB `CHECK`). The API
   never creates visits; the constructor exists so the algorithm can be unit-tested without a database.
8. **`createdAt` is UTC.** The pool uses `serverTimezone=UTC`, so `DATETIME(6)` stores UTC wall time and
   the API returns it with a `Z` suffix.

## Errors

9. **Which 400s carry `violations`.** Bean Validation failures (missing or blank `name`, `name` > 150,
   missing `phone`, missing or empty `visitDays`, unknown day like `SUN`) return `ValidationErrorResponse`
   with `violations`. Rules checked in the domain afterwards (phone with fewer than 10 digits,
   duplicate days) return a plain `ErrorResponse`. `violations` is optional in the YAML schema, so
   both match the contract. The YAML *example* shows a phone violation inside `violations`.
   **Open question for the developer:** should the phone rule also be a Bean Validation constraint
   so it appears in `violations`?
10. **Empty or broken bodies.** A missing body, broken JSON or a field of the wrong type
    (`"visitDays": "MON"`) fails while JSON-B reads the body. It returns 400 `"Request body is not valid
    JSON or a field has the wrong type"`.
11. **409 safety net.** The repository calls `flush()` inside the transaction. A `UNIQUE` violation then
    surfaces in `CustomerService` and is turned into `DuplicatePhoneException` instead of a 500 at commit time.

## Authentication and CORS

12. **Token lookup order:** environment variable `API_TOKEN`, then JVM system property `API_TOKEN`
    (GlassFish does not read `.env`), then the fallback `sellers-demo-token` with a warning. The
    developer's `.env` uses the same value as the fallback.
13. **`OPTIONS` answers 200 with Jersey's default body (WADL).** This is harmless: browsers only look at
    the status and the CORS headers.
