# Music-Streaming-Platform - Spotify version
A full-stack music streaming platform developed as a Web Technologies semester project at PUCIT, featuring audio streaming, playlist management, authentication, subscription billing, banking integration, analytics and AI-powered music recommendations using Java and Spring Boot.


## Run the project

You need JDK 21 or newer and Docker Desktop, which must be running.

1. Start the app: `.\mvnw.cmd spring-boot:run` (macOS or Linux: `./mvnw spring-boot:run`). This also starts PostgreSQL in Docker.
2. Open http://localhost:8080. Until the login module is ready, sign in as `user` with the password printed in the console.
3. Run the tests: `.\mvnw.cmd test`

## Project layout

| Package | Owner |
| --- | --- |
| `com.melodia.library` | Member 1 |
| `com.melodia.player` | Member 2 |
| `com.melodia.account` | Member 3 |
| `com.melodia.admin` | Member 4 |
| `com.melodia.common` | Everyone |

Database changes go in `src/main/resources/db/migration`. The README there explains how to name the files.

## Guide for team members

### Start your part

1. Get the latest code: `git switch main`, then `git pull`.
2. Make a branch for one task, for example `git switch -c feature/library-home`.
3. Write your code in your own package from the table above. Put only code that everyone uses in `common`.
4. Create your tables with a new Flyway file. Never change a Flyway file that is already in `main`, and never change the database by hand.
5. Run all the tests before you upload: `.\mvnw.cmd test`
6. Upload your branch and open a pull request into `main`.

### Already there for you to use

| What | Where |
| --- | --- |
| Rules for who can open which address | `common/config/SecurityConfig` |
| One clock in Pakistan time | `common/config/TimeConfig` |
| One shape for paged lists | `common/dto/PageResponse` |
| One shape for errors | `common/dto/ApiError` |

- Every address needs a login unless `SecurityConfig` says otherwise.
- Addresses under `/admin/` and `/api/admin/` are only for admins.
- POST, PUT, PATCH and DELETE requests need a CSRF token.
- Money is stored in whole cents, never as a decimal number.

### What the admin module needs from you

The admin backend is finished, but it shows sample data until your tables are in `main`. Please keep these points in mind when you design them.

**Member 1 (library)**

- The number of tracks, and each track's title and artist name.
- Create, edit and delete for artists, albums and tracks, under `/api/admin/`. The admin screens will use them.

**Member 2 (player and playlists)**

- One saved record each time a track is played, with the user, the track and the time.
- Plays for each day and for each track. A day starts at midnight in Pakistan.

**Member 3 (accounts and billing)**

- **Login:** the login name is the email, and the roles are `ROLE_USER` and `ROLE_ADMIN`. When your login works, remove `spring.security.user.roles=ADMIN` from `application.properties`.
- **Users:** search, change role, suspend, delete and count. Suspending a user must also end their open session.
- **Payments:** the statuses `PENDING`, `SUCCEEDED`, `FAILED` and `REFUNDED`, a `refundedAt` date, and a method that refunds the full amount.
- **Subscriptions:** the statuses `PENDING`, `ACTIVE`, `PAST_DUE`, `CANCELLED` and `EXPIRED`, and a method that cancels at the renewal date. Free users have no subscription record.
- **Refund and cancel:** check and change the status in one step, so two clicks at the same moment cannot do it twice.

The payment status names, `refundedAt` and the rule about free users are Member 4's proposals. Tell Member 4 if you want something different.

### How your code gets connected

The admin module asks for data through interfaces in `com.melodia.admin`. A `Sample...` class answers each one for now. When your part is in `main`, a class that uses your code takes its place, and the rest of the admin module stays the same.

| Interface | Data from |
| --- | --- |
| `DashboardStats` | Members 1, 2 and 3 |
| `UserDirectory` | Member 3 |
| `PaymentRecords`, `BillingActions` | Member 3 |
| `SubscriptionRecords`, `SubscriptionActions` | Member 3 |

All admin endpoints are listed in the [admin module README](src/main/java/com/melodia/admin/README.md).
