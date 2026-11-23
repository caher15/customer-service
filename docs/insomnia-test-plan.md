# Insomnia test plan

Demo script of main-spec.md §11. Import `openapi.yaml` into Insomnia, then set:

| Setting | Value |
|---|---|
| Base URL | `http://localhost:8080/sellers-api/api/v1` |
| Auth | Bearer Token → `sellers-demo-token` |
| Body | JSON (`Content-Type: application/json`) |

Run the rows in order on freshly seeded data. Rows 8 and 14 work together: row 8 creates a customer,
and row 14 deletes it using the `id` that row 8 returned.

| # | Request | Body | Expected |
|---|---|---|---|
| 1 | `GET /customers`, **no auth** | — | **401** `Missing or invalid token` |
| 2 | `GET /customers?limit=5&offset=0` | — | **200**, 5 items, `total` = all customers (12 seeded) |
| 3 | `GET /customers?limit=0` | — | **400** `limit must be between 1 and 100` |
| 4 | `GET /customers?status=DELETED` | — | **400** `status must be ACTIVE or INACTIVE` |
| 5 | `GET /customers/1` | — | **200**, Abarrotes Lupita, phone `3312345678` |
| 6 | `GET /customers/abc` | — | **400** `id must be a positive integer` |
| 7 | `GET /customers/9999` | — | **404** `Customer 9999 not found` |
| 8 | `POST /customers` | `{"name":"Tienda Nueva","phone":"33 9999 0000","visitDays":["TUE","MON"]}` | **201**, `Location` header, phone `3399990000`, days `["MON","TUE"]` |
| 9 | `POST /customers` | `{"name":"Tienda Domingo","phone":"3399990001","visitDays":["SUN"]}` | **400** with `violations: [{field: visitDays, message: SUN is not a valid visit day}]` |
| 10 | `POST /customers` | `{"name":"Lupita Copy","phone":"33 1234 5678","visitDays":["MON"]}` | **409** `Phone 3312345678 is already registered to customer 1` |
| 11 | `PUT /customers/1` | `{"name":"Abarrotes Lupita","phone":"3312345678","visitDays":["MON","THU"]}` | **200** |
| 12 | `PUT /customers/9999` | `{"name":"Nobody","phone":"3300000001","visitDays":["MON"]}` | **404** |
| 13 | `PUT /customers/1` | `{"name":"","phone":"3312345678","visitDays":["MON"]}` | **400** with `violations: [{field: name, message: name is required}]` |
| 14 | `DELETE /customers/{id from row 8}` | — | **204**, no body |
| 15 | `DELETE /customers/4` (already inactive) | — | **404** |
| 16 | `GET /customers/1/no-sale-streak` | — | **200** `{"customerId":1,"longestStreak":3,"from":"2026-11-16","to":"2026-11-23"}` |
| 17 | `GET /customers/3/no-sale-streak` | — | **200** `{"customerId":3,"longestStreak":0,"from":null,"to":null}` |
| 18 | Stop MySQL, then `GET /customers/1` | — | **500** `Unexpected error, please try again later`, no stack trace |

## Extra checks

| Request | Expected |
|---|---|
| Any request with `Bearer wrong-token` | 401 |
| `GET /customers/abc` without auth | 401 (auth is checked before parameters) |
| `GET /customers?limit=abc` / `?offset=-1` / `GET /customers/0` | 400 |
| `POST /customers` with body `{"name":` (broken JSON) | 400 |
| `POST /customers` with `"visitDays":["MON","MON"]` | 400 `visitDays must not contain duplicates (MON)` |
| `POST /customers` with `"phone":"331234567"` (9 digits) | 400 `phone must have at least 10 digits` |
| `PUT /customers/2` with customer 1's phone `3312345678` | 409 |
| `GET /customers/4` (inactive) | 200, `status: INACTIVE` |
| `GET /customers/4/no-sale-streak` (inactive) | 200, `longestStreak: 2` |
| `OPTIONS /customers` without auth (CORS preflight) | 200 |
| `PATCH /customers/1` | 405 with the JSON error body |

## Resetting the data

Rows 8 and 14 leave an extra INACTIVE customer behind, so the `total` in row 2 grows by one on each
run. To start clean, run `Schema.sql` again (it drops the database) and reload the seed data.
