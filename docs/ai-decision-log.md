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
