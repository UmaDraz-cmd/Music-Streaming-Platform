# AI decision log

How we used AI in this project, and who made each decision.

## Admin dashboard (Member 4)

### 31 December 2026: starter project

- **AI suggested:** Spring Boot 4.2.1, Java 21, PostgreSQL in Docker, and Flyway for database changes. AI wrote the starter project.
- **We decided:** to use PostgreSQL and to accept the starter, after running it on a laptop.
- **Why:** all four modules need the same base, so our branches can merge.

### 31 December 2026: what the dashboard numbers mean

- **AI suggested:** the meanings below, and pointed out that months were starting at midnight UTC, which is 5 AM in Pakistan.
- **We decided:** to accept them.
  - Monthly revenue is successful payments since the 1st of the month, minus refunds.
  - Active subscribers are users whose subscription is `ACTIVE`. Late payers (`PAST_DUE`) are not counted.
  - Recent signups are users who joined in the last 7 days.
  - A month starts at midnight Pakistan time.
- **Why:** everyone reading the dashboard should understand each number in the same way.

### 31 December 2026: an interface with sample data

- **AI suggested:** putting the dashboard numbers behind an interface, `DashboardStats`, with sample data behind it for now.
- **We decided:** to use it.
- **Why:** the user, payment and track tables belong to other members and are not ready yet. We can replace the sample data later without changing the service or the controller.
- **Who wrote it:** Member 4 typed `DashboardStats`, `SampleDashboardStats` and `DashboardService` using AI templates and hints. AI wrote `DashboardSummary` and `DashboardController`.

### 31 December 2026: only admins can open the admin pages

- **AI suggested:** one shared rule in `SecurityConfig` that covers every address under `/admin/`.
- **We decided:** to add it before building more admin features.
- **Why:** without it, any signed-in user could see the dashboard numbers.
- **Who wrote it:** AI wrote `SecurityConfig` and its tests, `AdminAccessTests`.

### 31 December 2026: plays per day

- **AI suggested:** counting days in Pakistan time, showing a day with no plays as 0, refusing dates in the wrong order, and allowing one year at most.
- **We decided:** to follow the same design as the summary: controller, service, interface and sample data. The details above are AI's choices.
- **Why:** the chart needs every day, and a very long date range would slow the app down.
- **Who wrote it:** AI wrote the code and the tests. AI also changed `DashboardService` to use one shared clock in Pakistan time, so tests can set the date.

### 31 December 2026: how we split the work

- **We decided:** AI writes the code from now on. Member 4 makes the design decisions and learns how each part works and why.

## User management (Member 4)

AI wrote all the code and tests in this section. Except where it says otherwise, the details are AI's choices, and Member 4 can still change them.

### 31 December 2026: sample users until the account module is ready

- **AI chose:** an interface, `UserDirectory`, with 40 made-up users kept in memory. No `User` or `Role` table was created.
- **Why:** Member 3 owns users and roles. When that module is ready, one class is replaced and the rules stay the same.

### 31 December 2026: rules for changing users

- **AI chose:**
  - Admins cannot change or delete their own account here.
  - Only a suspended user can be deleted. The delete is permanent.
  - A refused action returns 409 with the reason.
- **We decided:** Member 4 confirmed that a delete is permanent, and only allowed after the user is suspended.
- **Why:** an admin cannot lock themselves out by mistake, and a delete always takes two steps.

### 31 December 2026: the audit log

- **AI chose:** one `audit_log` table that records who, what, on whom and when. The change and its record are in one database transaction. The table has no link to the user table.
- **Why:** there should never be a change without a record, or a record without a change. The history must also stay after a user is deleted.

### 31 December 2026: paged lists and errors

- **AI chose:** 20 users per page, 100 at most, sorted only by email, name or sign-up date. AI also added two small shared classes in `common`, `PageResponse` and `ApiError`.
- **Why:** the module guide says lists must be paged and errors must have one common shape.
