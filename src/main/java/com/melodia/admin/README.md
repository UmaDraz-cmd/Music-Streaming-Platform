# Admin module (Member 4)

Lets staff see the numbers, manage users, and handle payments and subscriptions. This is the backend. The pages come last.

## Endpoints

All of them need the `ADMIN` role. Every request that changes something also needs a CSRF token.

| Method and path | What it does |
| --- | --- |
| `GET /admin/api/stats/summary` | The five dashboard numbers |
| `GET /admin/api/stats/plays?from=&to=` | Plays for each day |
| `GET /admin/api/stats/top-tracks?from=&to=&limit=` | Most-played tracks, 10 unless `limit` says otherwise |
| `GET /admin/api/users` | User list: `search`, `role`, `enabled` |
| `GET /admin/api/users/{id}` | One user |
| `PATCH /admin/api/users/{id}` | Change `role` or `enabled` |
| `DELETE /admin/api/users/{id}` | Delete a suspended user |
| `GET /admin/api/users/export` | CSV file, same filters as the list |
| `GET /admin/api/payments` | Payment list: `search`, `status`, `from`, `to` |
| `GET /admin/api/payments/revenue?months=` | Received, refunded and net for each month |
| `POST /admin/api/payments/{id}/refund` | Full refund |
| `GET /admin/api/payments/export` | CSV file, same filters as the list |
| `GET /admin/api/subscriptions` | Subscription list: `search`, `status`, `planId` |
| `GET /admin/api/subscriptions/plans` | Subscriptions for each plan and status |
| `POST /admin/api/subscriptions/{id}/cancel` | Cancel at the renewal date |

Lists also take `page` (the first is 0), `size` (100 at most) and `sort`, such as `sort=createdAt,desc`.

## Database

This module owns one table, `audit_log`: who did what, to what, and when.

## Sample data

Users, payments, subscriptions, tracks and plays are made up and kept in memory. Only `audit_log` is real. Each `Sample...` class is replaced when the real tables are in `main`.

## What we need from the other members

- **Member 1:** the number of tracks, and track titles with artist names.
- **Member 2:** plays for each day and each track, with days in Pakistan time.
- **Member 3:**
  - Users: search, change role, suspend, delete, and count. The login name must be the email. Suspending a user must also end their open session.
  - Payments: the statuses `PENDING`, `SUCCEEDED`, `FAILED`, `REFUNDED`, a `refundedAt` date, and a refund method that checks and changes the status in one step.
  - Subscriptions: no record for free users, and a cancel method that checks and changes the status in one step.
  - Exports: read rows from the database in small groups, never all at once.
  - Indexes on `created_at`, `status` and `email`.

## Tests

`.\mvnw.cmd test` runs everything. Docker Desktop must be open, because some tests use a real PostgreSQL.
