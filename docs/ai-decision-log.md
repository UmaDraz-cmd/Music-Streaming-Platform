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

## Payment reports (Member 4)

AI wrote all the code and tests in this section. The details are AI's choices, and Member 4 can still change them.

### 31 December 2026: sample payments until the billing module is ready

- **AI chose:** two interfaces. `PaymentRecords` reads payments, and `BillingActions` asks billing for a refund. One class of made-up payments, `SamplePayments`, answers both for now. No `Payment` table was created.
- **Why:** Member 3 owns payments. Reading a report and moving money are different jobs, so they are kept apart.

### 31 December 2026: payment statuses

- **AI chose:** `PENDING`, `SUCCEEDED`, `FAILED` and `REFUNDED`. The module guide does not name them, so the team still has to agree.
- **Why:** these are the fewest names that cover the payment list, the revenue and refunds.

### 31 December 2026: how a refund affects revenue

- **AI chose:** a refund is subtracted in the month the money goes back, not the month of the payment. This needs one extra field from Member 3, `refundedAt`.
- **Why:** the numbers of a finished month never change afterwards. It follows the rule already agreed for the dashboard: successful payments minus refunds, in Pakistan time.
- **Also changed:** the dashboard's revenue number now comes from the same sample payments, so both pages show the same amount.

### 31 December 2026: refund rules

- **AI chose:**
  - Only a successful payment can be refunded, always in full, and only once.
  - Billing checks and changes the status in one step, so two admins clicking together cannot refund twice.
  - The audit record is written before the money moves, in one transaction. If billing refuses or fails, the record is undone.
  - A refund does not cancel the subscription.
- **Why:** money must not be given back twice, and every refund needs a name and a time next to it.
- **We decided:** Member 4 confirmed full refunds only. Partial refunds are not needed.

## Subscription reports (Member 4)

AI wrote all the code and tests in this section. The details are AI's choices, and Member 4 can still change them.

### 1 January 2027: sample subscriptions until the billing module is ready

- **AI chose:** two interfaces, as for payments. `SubscriptionRecords` reads subscriptions and plans, and `SubscriptionActions` asks billing to cancel one. `SampleSubscriptions` answers both for now. No `Subscription` or `Plan` table was created.
- **Why:** Member 3 owns plans and subscriptions.
- **Also changed:** the dashboard's active subscribers now come from the same sample subscriptions, so both pages show the same number.

### 1 January 2027: numbers for each plan and status

- **AI chose:** one entry for each plan with all five statuses from the module guide, showing 0 where there are none. The sample has two plans, Premium and Family, because it assumes free users have no subscription record. The team still has to agree on that.
- **Why:** the page always gets the same shape. If free users had an `ACTIVE` subscription, they would be counted as active subscribers on the dashboard.

### 1 January 2027: cancelling a subscription

- **AI chose:**
  - An admin can cancel a subscription that is `ACTIVE` or `PAST_DUE`.
  - It becomes `CANCELLED` at once and does not renew. The user keeps it until the renewal date, and then it becomes `EXPIRED`.
  - No money is given back. A refund is a separate action.
  - The cancellation and its audit record are in one transaction.
- **Why:** the module guide says a subscription is cancelled at the end of its period, and that the admin module must call billing instead of changing its tables.

## Completing the admin backend (Member 4)

AI wrote all the code and tests in this section. Except where it says otherwise, the details are AI's choices, and Member 4 can still change them.

### 1 January 2027: backend first, frontend last

- **We decided:** Member 4 wants the backend completed and checked now. The admin pages come last, after seeing how the other members build theirs.
- **Why:** all pages should look like one app.

### 1 January 2027: CSV export of payments and users

- **AI chose:**
  - The file uses the same filters as the list and holds every match, oldest first. Times are in Pakistan time and money is in cents.
  - Rows are written one by one, so a large file does not fill the memory.
  - Text that starts like a formula gets an apostrophe in front.
- **Why:** the module guide asks for both exports. Users choose their own names, and Excel could run a name such as `=1+1` as a formula on the admin's computer.

### 1 January 2027: most-played tracks

- **AI chose:** a list of 10 tracks, 50 at most, for up to one year, with sample tracks for now.
- **Why:** the module guide lists top tracks as one of the admin reports.

### 1 January 2027: problems found in the final check

- **AI found and fixed:**
  - The dashboard showed 1250 users while the user list had 40. Both now count the same sample users.
  - Some sample users had paid before they joined. Their dates now make sense.
  - A date very far in the future caused a server error. Dates outside 2000 to 2100 now get a clear 400 answer.
  - The module guide puts Member 1's admin addresses under `/api/admin/`, which our rule did not cover. The rule in `SecurityConfig` now covers them too.
