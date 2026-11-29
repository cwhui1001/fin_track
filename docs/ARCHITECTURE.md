# FinTrack system architecture

FinTrack is a Java 21 / Spring Boot 3.5.16 API and Next.js 16 / React 19 application with MySQL 8 and Flyway. The browser uses one origin. No hosting platform has been selected or deployed.

## Directory map

- src/main/java/com/fintrack/: auth, security, user, transaction, category, budget, dashboard, savings, health, exception
- src/main/resources/: application.yml, application-prod.yml, db/migration/V1 through V6
- src/test/java/com/fintrack/: API, ownership, session, financial, concurrency and migration tests
- frontend/src/app/: public auth routes, protected (app) routes, api/[...path] proxy, shared layout/styles
- frontend/src/components/: auth, layout, common, ui, dashboard, transactions, categories, budgets, savings, analytics, settings
- frontend/src/lib/: api, contracts, validation, proxy, exact money/date formatting
- frontend/src/hooks/use-finance.ts: owner-prefixed queries and invalidation
- frontend/tests/: unit/component tests and e2e browser workflows
- deploy/: placeholder production environment templates
- Dockerfile, frontend/Dockerfile: separate non-root runtime images
- docs/: learning, deployment, security review and review-only commit plans

## Request and authentication flow

Browser -> React Hook Form/Zod -> typed fetch client -> Next same-origin API route -> allowlisted proxy -> Spring Security -> validated controller DTO -> transactional service -> owner-scoped JPA repository -> MySQL.

The browser holds an HttpOnly session cookie. The client obtains a masked CSRF token in memory and sends it on writes. Login rotates the session ID and invalidates the old CSRF token. All finance queries use the principal's database user ID. Foreign IDs return 404. Cache keys include that user ID; logout/expiry/account changes clear cached financial information.

Production additionally authenticates Next-to-Spring requests with a server-only shared proxy secret. Public health endpoints bypass that service check and return only UP/DOWN. Password changes verify the current password, enforce BCrypt's byte limit/strength rules, increment a database password version and sign out the current session. Older principals are rejected on their next request across instances.

## Database relationships

users 1:N categories, transactions, budgets and savings_goals. Transactions reference an owned category of matching type; budgets reference an owned expense category. Composite foreign keys protect category/type/owner consistency. V4 legacy NULL owners remain quarantined.

savings_goals 1:N savings_contributions. Each history row records CONTRIBUTION or WITHDRAWAL, positive amount, balance_after, note and timestamp. Goal deletion cascades its history only. There is no relationship from savings allocations to transaction amounts: savings do not change net balance, income, expenses or budgets.

V5 adds savings tables and indexes/check constraints. V6 adds account theme, MYR display preference and password version, with defaults for existing users. V1-V4 are unchanged. Saved totals are updated with history in a single transaction under a pessimistic row lock. Withdrawal below zero and decimal overflow are rejected before persistence. Completion/progress/remaining values are calculated with BigDecimal; overfunded goals are complete and remaining amount is zero.

## API overview

All financial/settings endpoints require authentication; all writes also require CSRF. Production requires the proxy service header as well.

| Method | Endpoint | Behavior |
| --- | --- | --- |
| GET | /api/health/live, /api/health/ready | Public liveness / database readiness |
| GET | /api/v1/auth/csrf, /api/v1/auth/me | CSRF bootstrap / current account |
| POST | /api/v1/auth/register, /api/v1/auth/login, /api/v1/auth/logout | Registration, session login/logout |
| PUT | /api/v1/users/me | Existing name/email update with current-password confirmation |
| PUT | /api/v1/users/me/preferences | theme LIGHT/DARK/SYSTEM, defaultCurrency MYR, currencyDisplay SYMBOL/CODE |
| PUT | /api/v1/users/me/password | currentPassword/newPassword; 204, then sign in again |
| GET/POST | /api/transactions, /categories, /budgets | Existing lists/create |
| GET/PUT/DELETE | /api/transactions/{id}, /categories/{id}, /budgets/{id} | Existing owned CRUD |
| GET | /api/transactions/export | UTF-8/BOM CSV; fromDate/toDate/categoryId/type/search filters, all matching owned rows |
| GET/POST | /api/savings-goals | Paginated goals / create (name,targetAmount,targetDate,description) |
| GET/PUT/DELETE | /api/savings-goals/{id} | Owned goal read/edit/delete |
| GET/POST | /api/savings-goals/{id}/contributions | Paginated history / record positive amount, kind and optional note |
| GET | /api/dashboard/summary, /monthly, /spending-by-category, /recent-transactions, /budget-progress | Existing owner-scoped dashboard data |
| GET | /api/dashboard/comparison?year=2027&month=1 | Current/prior month values and exact income/expense/savings deltas |

Goal lists default to 12 per page; history defaults to 20 (frontend requests 10). Both accept page >=0 and size 1..100. Goal status is derived ACTIVE/COMPLETED, and the current saved amount can change only through append-only allocations. Target dates support years 1000..9999; past dates are allowed for historical tracking.

CSV columns: Description, Category, Amount, Type, Transaction Date. Monetary values use two decimal places, dates use ISO format, rows use CRLF, quoted text escapes embedded quotes. Spreadsheet formula prefixes and initial controls are escaped with an apostrophe. The server exports in 500-row chunks within one repeatable-read transaction. The proxy streams the response with a 60-second timeout; hosted function limits still apply.

Analytics reuses persisted monthly totals and budget status. Comparisons roll January back to December; the lower supported date boundary uses zero prior data. No fake percentages or client-side authoritative totals exist. Currency display switches RM/MYR formatting only; no exchange rate, currency conversion or relabeling into other currencies is implemented.
