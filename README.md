# FinTrack - Milestone 5

Personal finance REST API using Java 21, Spring Boot, Spring Data JPA, Maven, MySQL 8, and Flyway. Includes categorized transactions, monthly expense budgets, and real-data financial dashboards. Includes session-based authentication, CSRF protection, and per-user financial isolation. Includes a responsive Next.js frontend with authenticated finance workflows.

## Run locally

Requirements: JDK 21, Docker Compose (or MySQL 8.0.19+), and internet access for the first Maven build. The Maven wrapper supplies Maven 3.9.11.

Run commands from the repository directory. Set `JAVA_HOME` to JDK 21; the machine default may point to Java 17. A previously downloaded local SDK can be selected in PowerShell:

```powershell
$env:JAVA_HOME = (Resolve-Path '.tools/jdk-21.0.13.0.2+1').Path
$env:SERVER_PORT = '8081'
```

Otherwise use the path to your installed JDK 21. Check it with `.\mvnw.cmd -version`.

For a new installation, copy `.env.example` to `.env` and replace both password placeholders. Keep an existing `.env`; do not overwrite your credentials.

```powershell
# Only if .env does not already exist:
Copy-Item .env.example .env
# Edit passwords before starting MySQL.
docker compose up -d --wait

$env:DB_USERNAME = 'fintrack'
$dbSecret = Read-Host 'Database password (matching your existing .env)' -AsSecureString
$env:DB_PASSWORD = [System.Net.NetworkCredential]::new('', $dbSecret).Password
Remove-Variable dbSecret
.\mvnw.cmd spring-boot:run
```

Compose reads `.env`; Spring Boot does not. Set the matching database credentials in the shell that starts Java. Optional variables: `DB_HOST` (127.0.0.1), `DB_PORT` (**3307**), `DB_NAME` (fintrack), and `SERVER_PORT` (8080). For an existing MySQL server, create the database and a dedicated user with schema privileges, then set the variables. Do not run the application as the database root user.

On macOS/Linux use `export JAVA_HOME=...`, `export DB_USERNAME=...`, `export DB_PASSWORD=...`, and `./mvnw spring-boot:run`.

The API remains loopback-bound. The commands above select **127.0.0.1:8081**, since Windows/IIS can reserve port 8080 (the application default). Compose publishes MySQL at **127.0.0.1:3307 -> 3306**. Financial endpoints require login and ownership checks; keep local development on loopback.


## Authentication and user isolation (Milestone 3)

All financial endpoints now require a signed-in session. Existing finance URLs remain unchanged. There are no JWTs or localStorage authentication tokens.

| Method | Endpoint | Result |
| --- | --- | --- |
| GET | `/api/v1/auth/csrf` | Public; create/reuse anonymous session and obtain `{headerName, token}` |
| POST | `/api/v1/auth/register` | 201 user DTO; does not sign in automatically |
| POST | `/api/v1/auth/login` | 200 user DTO; rotate session ID, save authentication, clear previous CSRF token |
| POST | `/api/v1/auth/logout` | 204; invalidate session and expire JSESSIONID cookie; handled by Spring Security |
| GET | `/api/v1/auth/me` | Current user profile, or 401 for missing/expired authentication |
| PUT | `/api/v1/users/me` | Update name/email with current-password confirmation; requires authentication and CSRF |

Registration body: `{"name":"Your Name","email":"you@example.com","password":"your chosen strong password"}`. Login body: `{"email":"you@example.com","password":"your chosen password"}`. Profile updates require `name`, `email`, and `currentPassword`.

Names are nonblank, trimmed, and at most 100 characters. Emails are trimmed, normalized to lowercase, validated, and unique. Passwords are not trimmed. New passwords require at least 12 Unicode characters, uppercase, lowercase, a digit, a non-whitespace symbol, and at most **72 UTF-8 bytes** (BCrypt's limit). Login and password-confirmation inputs also enforce the byte limit. Only BCrypt hashes (cost 12) are stored. Response DTOs never include passwords/hashes. Profile updates do not change passwords; changing email changes the next login address while retaining the current session's immutable user ID.

A duplicate email returns 409. Invalid fields return 400. Wrong password/unknown email return the same generic 401, without redirects or account-existence details from login. A missing/invalid CSRF token returns 403, including for registration, login, and logout. Therefore an unauthenticated unsafe request without CSRF may return 403 before the authentication check. Reading protected endpoints without a valid session returns 401. Foreign record IDs return the same 404 status as missing records.

### Legacy records are preserved, not automatically claimed

**V4 leaves all existing categories, transactions, and budgets with NULL owners.** They are quarantined: no normal user can view, edit, delete, or include them in totals. Registration creates 13 separate default categories for that account and never assigns legacy records to the first registrant. A new account may therefore see zero transactions while old rows still exist safely in the database.

V1-V3 remain unchanged. V4 adds users, nullable owner foreign keys, owner-scoped category uniqueness, composite category/type/owner foreign keys, and owner/date indexes. MySQL **8.0.19+** is required for the portable DROP CONSTRAINT syntax used by V4; the configured MySQL 8.0 image satisfies this.

No public legacy-claim or owner-change endpoint exists. Inspect quarantine counts through an authenticated database administrator connection:

```sql
SELECT COUNT(*) FROM categories WHERE user_id IS NULL;
SELECT COUNT(*) FROM transactions WHERE user_id IS NULL;
SELECT COUNT(*) FROM budgets WHERE user_id IS NULL;
```

Any assignment must be an explicit, reviewed administrator operation with a database backup and verified intended user. Map selected legacy transactions/budgets to that user's owned matching categories and set their user_id together in a transaction. Resolve category-name and existing monthly-budget conflicts first. Do not blindly assign every NULL row or overwrite an existing budget. Until such a review, keep legacy rows quarantined.

### Cookie and CSRF lifecycle

The server uses an HttpOnly `JSESSIONID` cookie with Path=/, SameSite=Lax by default, cookie-only tracking, and a 30-minute inactivity timeout. Native HTTPS requests automatically receive Secure session cookies. Login changes the session ID and erases password credentials from the stored principal. Logout destroys the session and expires its cookie. Session storage is in the running application process; restarting the backend signs users out.

1. GET `/api/v1/auth/csrf`, retaining the session cookie.
2. Include the returned token in the returned header name (normally `X-CSRF-TOKEN`) on every POST, PUT, or DELETE, including register/login.
3. After a successful login, GET CSRF again using the updated session cookie. The previous token is invalid.
4. After logout or expiration, obtain a new anonymous CSRF token before another login/registration.
5. A 401 on protected reads means sign in again; login/profile confirmation can also return 401 for invalid credentials. A 403 for CSRF means refresh the token for the current session; do not blindly retry financial writes.

CSRF tokens are returned as masked values by Spring Security and stored server-side in the session. No JavaScript-readable authentication cookie is required. Read-only GETs do not mutate financial data.

### PowerShell authentication example

Start the app on port 8081 as described above, then run this in another terminal. Password input is prompted instead of saved in a script:

```powershell
$base = 'http://127.0.0.1:8081'
$browser = New-Object Microsoft.PowerShell.Commands.WebRequestSession
$csrf = Invoke-RestMethod "$base/api/v1/auth/csrf" -WebSession $browser
$headers = @{}
$headers[$csrf.headerName] = $csrf.token

$securePassword = Read-Host 'Account password (12+ chars, upper/lower/digit/symbol)' -AsSecureString
$password = [System.Net.NetworkCredential]::new('', $securePassword).Password
$email = 'you@example.com'

# Run registration once for a new account; skip it for an existing account.
$registerBody = @{name='Your Name'; email=$email; password=$password} | ConvertTo-Json
Invoke-RestMethod "$base/api/v1/auth/register" -Method Post -WebSession $browser -Headers $headers -ContentType 'application/json' -Body $registerBody

$loginBody = @{email=$email; password=$password} | ConvertTo-Json
Invoke-RestMethod "$base/api/v1/auth/login" -Method Post -WebSession $browser -Headers $headers -ContentType 'application/json' -Body $loginBody

# Login rotated the session and invalidated the old CSRF token.
$csrf = Invoke-RestMethod "$base/api/v1/auth/csrf" -WebSession $browser
$headers = @{}
$headers[$csrf.headerName] = $csrf.token
Invoke-RestMethod "$base/api/v1/auth/me" -WebSession $browser
Invoke-RestMethod "$base/api/categories" -WebSession $browser
Invoke-RestMethod "$base/api/dashboard/summary?year=2026&month=11" -WebSession $browser

# Example profile update (current password confirmation is required).
$profileBody = @{name='Updated Name'; email=$email; currentPassword=$password} | ConvertTo-Json
Invoke-RestMethod "$base/api/v1/users/me" -Method Put -WebSession $browser -Headers $headers -ContentType 'application/json' -Body $profileBody

Invoke-RestMethod "$base/api/v1/auth/logout" -Method Post -WebSession $browser -Headers $headers
Remove-Variable password,securePassword,registerBody,loginBody,profileBody
```

The finance examples below must now also use `-WebSession $browser` for reads and both `-WebSession $browser -Headers $headers` for writes, while logged in. Retrieve your own category IDs; no client-supplied user ID is accepted as ownership proof.

### Optional direct API access and deployment

Milestone 4 uses a same-origin Next API proxy (see frontend startup below), so no backend CORS change is needed. If a different client calls Spring directly across browser origins, explicitly allow its exact origin in the Java process:

```powershell
$env:CORS_ALLOWED_ORIGINS = 'http://localhost:3000'
```

CORS is disabled for cross-origin requests by default. Allowed origins are exact HTTP(S) origins without paths or wildcards; credentials are allowed only for those origins. Preflight supports GET/POST/PUT/DELETE and Content-Type/X-CSRF-TOKEN headers. Use the same hostname on both sides during local development (localhost with localhost, or 127.0.0.1 with 127.0.0.1) so SameSite cookies behave predictably.

Browser fetch calls must use `credentials: "include"`. Fetch CSRF, keep its header/token in memory, send it with JSON writes, then fetch a new token after login/logout. Do not put session identifiers or authentication tokens in localStorage. The browser manages the HttpOnly session cookie; JavaScript cannot read it. Next.js server-side calls need deliberate forwarding of the incoming session cookie and any returned Set-Cookie headers; browser credentials options alone do not do this for server-side fetches.

For genuinely cross-site HTTPS hosting, set an exact HTTPS frontend origin and configure the backend process:

```powershell
$env:SERVER_SERVLET_SESSION_COOKIE_SECURE = 'true'
$env:COOKIE_SAME_SITE = 'none'
$env:SESSION_TIMEOUT = '30m'
```

SameSite=None requires Secure and HTTPS; prefer same-site hosting because browsers may block third-party cookies. For TLS termination at a reverse proxy, force Secure as above and configure forwarded headers only for your trusted proxy. Keep the API loopback-bound unless a deliberate deployment changes that boundary. HttpOnly and CSRF do not replace frontend XSS prevention.

No password-reset, email-verification, MFA, or login rate-limiting feature is included. Add deployment-level rate limiting before public hosting. Multiple backend replicas require shared session storage/sticky routing; this milestone uses in-memory sessions.

## Existing data and migrations

V1-V3 are unchanged. Normal application startup applies pending migrations, including V4 described above. Earlier migrations remain:

- `V2__add_categories.sql`: creates and seeds five income/eight expense categories; assigns existing income rows to **Other Income** and expense rows to **Other**, preserving IDs, descriptions, amounts, types, and dates; then makes categories mandatory.
- `V3__add_budgets.sql`: adds monthly budgets, positive limits, unique category/year/month constraints, and expense-category foreign keys.

New foreign keys enforce matching transaction/category types and expense-only budgets. Indexes cover category/date/type and year/month filtering. Hibernate remains at `ddl-auto: validate`; it never changes the schema.

Flyway migrations also run on an empty database. Do not edit applied migrations, reset the database, or delete Docker volumes. `docker compose down` retains the named data volume. Changing passwords in `.env` does not update credentials inside an initialized database.

## REST endpoints

Base URL: `http://127.0.0.1:8081`. All finance routes below require the authenticated session; unsafe methods also require CSRF. POST returns 201 with a Location header, GET/PUT return 200, and DELETE returns 204. Missing records return 404. Validation failures return 400; duplicate records or attempts to delete/change the type of an in-use category return 409. Errors use `application/problem+json`; body validation includes an `errors` field map.

| Method | Endpoint | Purpose / query parameters |
| --- | --- | --- |
| POST, GET | `/api/categories` | Create / list; optional `type=INCOME\|EXPENSE` |
| GET, PUT, DELETE | `/api/categories/{id}` | Get / replace / delete an unused category |
| POST, GET | `/api/transactions` | Create / paginated list; `categoryId`, `type`, `fromDate`, `toDate`, `page`, `size` |
| GET, PUT, DELETE | `/api/transactions/{id}` | Get / replace / delete |
| POST, GET | `/api/budgets` | Create / paginated list; optional `categoryId`, `year`, `month`, `page`, `size` |
| GET, PUT, DELETE | `/api/budgets/{id}` | Get progress / replace / delete |
| GET | `/api/dashboard/summary` | All-time totals plus selected month's income, expenses, savings, and rate; `year`, `month` |
| GET | `/api/dashboard/monthly` | Twelve ordered income/expense/savings entries, including zero months; `year` |
| GET | `/api/dashboard/spending-by-category` | Expense totals and percentages by category for `year`, `month` |
| GET | `/api/dashboard/recent-transactions` | Paginated, sorted by date descending then ID; `categoryId`, `type`, `fromDate`, `toDate`, `page`, `size` |
| GET | `/api/dashboard/budget-progress` | Budget page for `year`, `month`; optional `categoryId`, `page`, `size` |

Transaction lists retain descending ID order. Page numbers start at zero; sizes are 1-100, default 20 (recent transactions default 5). Page responses contain `content`, `page`, `size`, `totalElements`, `totalPages`. Date filters are inclusive ISO dates and `fromDate <= toDate`. Unknown positive category filters return an empty page. Budget list period filters are optional independently. Dashboard period fields default independently to the server's current year/month; specify both for repeatable results.

### Categories and transactions

Category create/replace body:

```json
{"name":"Food & Drinks","type":"EXPENSE"}
```

Names are trimmed, limited to 100 characters, and unique without regard to case within each type. The same name may be used once for INCOME and once for EXPENSE. Used categories may be renamed, but cannot be deleted or switched between types while referenced by transactions or budgets.

**Milestone 2 contract change:** new and replacement transaction requests must supply a positive `categoryId`. Retrieve categories first and use their actual IDs. The example below assumes the returned expense category has ID 6; do not assume fixed IDs on an existing database.

```json
{
  "description": "Groceries",
  "amount": 42.50,
  "type": "EXPENSE",
  "transactionDate": "2026-11-07",
  "categoryId": 6
}
```

All five fields are required for POST and PUT. Responses include the original fields plus `category: {id, name, type}`. Descriptions are nonblank, trimmed, and at most 255 characters before trimming. Amounts must be positive, with at most 17 integer digits and two decimal places. Both income and expenses use positive amounts; type supplies the direction. Dates and years use MySQL's supported range, 1000-9999. Future transaction dates are allowed. Unknown JSON fields are rejected. This milestone assumes one implicit currency.

### Budgets and calculations

Budget create/replace body (use an actual expense category ID):

```json
{"categoryId":6,"year":2026,"month":11,"limitAmount":500.00}
```

Limits follow the same positive decimal rules as transaction amounts. Only one budget may exist per category/year/month; budgets apply only to expense categories.

A response includes `id`, `category`, `year`, `month`, `limitAmount`, `spentAmount`, `remainingAmount`, `utilizationPercentage`, and `status`.

- Spending is the sum of persisted expenses in that category from the month's first through last calendar date, including leap days.
- Remaining = limit - spending; it becomes negative when over budget.
- Utilization = spending / limit * 100, rounded HALF_UP to two decimal places.
- `NORMAL`: below 80%; `WARNING`: at least 80%, including exactly 100%; `EXCEEDED`: spending strictly exceeds the limit.
- Status compares exact amounts before percentage rounding. No spending yields 0.00%, the full remaining limit, and NORMAL.
- Changes to transaction amount, date, type/category, or deletion are reflected in the next budget/dashboard request. No cached financial totals are stored.

The summary uses all-time income/expenses for `totalIncome`, `totalExpenses`, `netBalance`; selected-month figures use `monthlyIncome`, `monthlyExpenses`, `monthlySavings`. Net balance and savings subtract expenses from income. `savingsRate = savings / income * 100`, rounded HALF_UP to two decimal places; it is **null/unavailable** when income is zero or negative. Negative savings/rates are allowed. Spending percentages are rounded independently, so displayed shares may not sum to exactly 100%.

### PowerShell finance verification

Use the authenticated browser session and refreshed headers from the authentication example; postpone its logout until these requests are finished.

```powershell
$base = 'http://127.0.0.1:8081'
$categories = Invoke-RestMethod "$base/api/categories?type=EXPENSE" -WebSession $browser
$categoryId = $categories[0].id
$body = @{description='Groceries'; amount=42.50; type='EXPENSE'; transactionDate='2026-11-07'; categoryId=$categoryId} | ConvertTo-Json
$transaction = Invoke-RestMethod "$base/api/transactions" -Method Post -ContentType 'application/json' -Body $body -WebSession $browser -Headers $headers
Invoke-RestMethod "$base/api/transactions?categoryId=$categoryId&fromDate=2026-11-01&toDate=2026-11-30" -WebSession $browser
Invoke-RestMethod "$base/api/dashboard/summary?year=2026&month=11" -WebSession $browser
Invoke-RestMethod "$base/api/dashboard/monthly?year=2026" -WebSession $browser
Invoke-RestMethod "$base/api/dashboard/spending-by-category?year=2026&month=11" -WebSession $browser
Invoke-RestMethod "$base/api/dashboard/budget-progress?year=2026&month=11" -WebSession $browser
# Remove only the transaction created by this example when finished:
Invoke-RestMethod "$base/api/transactions/$($transaction.id)" -Method Delete -WebSession $browser -Headers $headers
```


## Tests and packaging

```powershell
.\mvnw.cmd clean verify
& "$env:JAVA_HOME/bin/java.exe" -jar target/fintrack-0.0.1-SNAPSHOT.jar
```

Default tests need no MySQL credentials: they use isolated in-memory H2 databases in MySQL mode, real Flyway migrations, schema validation, JUnit 5, Mockito, and MockMvc. Tests cover CRUD, validation, relationships, duplicate constraints, filters, money precision, budget thresholds, summaries, empty datasets, month/year/leap-day boundaries, and missing records. The finance migration test retains its V1-to-V3 scenario. A separate ownership migration test upgrades V3 to V4 and checks quarantine, preservation and owner constraints. New authentication/ownership tests exercise real security filters, sessions and CSRF.

### Run against Docker MySQL

Use a **dedicated test database**, never `fintrack`. API tests delete budgets, transactions, categories, and users before each test and require MySQL database names containing `_test`.

Connect as an administrator without putting the root password in a command argument:

```powershell
docker compose exec mysql mysql -u root -p
```

Inside MySQL, create a fresh test schema and grant privileges to your existing application user (replace `fintrack` if your username differs):

```sql
CREATE DATABASE fintrack_test;
GRANT ALL PRIVILEGES ON fintrack_test.* TO 'fintrack'@'%';
```

Then run:

```powershell
$env:TEST_DB_URL = 'jdbc:mysql://127.0.0.1:3307/fintrack_test?connectionTimeZone=UTC'
$env:TEST_DB_USERNAME = 'fintrack'
$env:TEST_DB_PASSWORD = 'your-local-database-password'
.\mvnw.cmd verify
```

This runs the API/persistence suite on MySQL; the migration-preservation test still uses its separate H2 database by default.

To verify the V1-to-V3 upgrade on MySQL too, create a **second empty schema**, for example `fintrack_migration_test_run1`, grant the same user access, and set:

```powershell
$env:MIGRATION_TEST_DB_URL = 'jdbc:mysql://127.0.0.1:3307/fintrack_migration_test_run1?connectionTimeZone=UTC'
.\mvnw.cmd verify
```

To verify V3-to-V4 ownership migration as well, create another empty test schema and grant access:

```sql
CREATE DATABASE fintrack_ownership_test_run1;
GRANT ALL PRIVILEGES ON fintrack_ownership_test_run1.* TO 'fintrack'@'%';
```

```powershell
$env:OWNERSHIP_MIGRATION_TEST_DB_URL = 'jdbc:mysql://127.0.0.1:3307/fintrack_ownership_test_run1?connectionTimeZone=UTC'
.\mvnw.cmd verify
```

That test uses TEST_DB_USERNAME/TEST_DB_PASSWORD and must not share either other test schema.

Use a newly named, empty migration schema for each run: that test intentionally begins at V1 and does not reset or clean existing schemas. It uses `TEST_DB_USERNAME` and `TEST_DB_PASSWORD`. Afterwards unset test overrides to return to H2:

```powershell
Remove-Item Env:TEST_DB_URL,Env:TEST_DB_USERNAME,Env:TEST_DB_PASSWORD,Env:MIGRATION_TEST_DB_URL,Env:OWNERSHIP_MIGRATION_TEST_DB_URL -ErrorAction SilentlyContinue
```

Reports are in `target/surefire-reports`. Milestone 3 verification on Java 21: **144 tests passed on H2 and 144 on Docker MySQL**, with no failures, errors or skipped tests; the executable JAR built successfully. A packaged-JAR HTTP test also passed cookie/session rotation, CSRF enforcement, registration/login/profile, cross-user 404s, isolated totals, logout invalidation and CORS rejection. MySQL verification used three fresh isolated test schemas, including V1-to-V3 and V3-to-V4 upgrade fixtures. The application's schema/records fingerprint stayed unchanged, no Docker volume was deleted, and test schemas were retained. Normal application startup will apply pending V4 to its configured database.

## Troubleshooting

- Wrong Java: `.\mvnw.cmd -version` must report Java 21; check `JAVA_HOME`.
- Connection refused: check Docker readiness and **host port 3307**, not container port 3306.
- Access denied: match shell credentials to the initialized database; editing `.env` alone does not change stored passwords.
- 400: inspect field errors, category/type matching, positive decimal limits, required category ID, and date/year/month ranges.
- 409: check category-name or budget-period duplicates, or references preventing category deletion/type changes.
- Migration checksum failure: restore the original migration and create a new version; do not repair by deleting data.
- A MySQL CHECK violation may appear as an uncategorized JDBC exception in raw SQL tests, while H2 translates it differently. Check the named database constraint, not only the Java exception subtype.
- Mockito's dynamic-agent warning on Java 21 is non-failing; no tests are skipped because of it.

See [docs/LEARNING_GUIDE.md](docs/LEARNING_GUIDE.md) for architecture and beginner Java/JPA explanations.

Implementation references: [Spring Security 6.5 session persistence](https://docs.spring.io/spring-security/reference/6.5/servlet/authentication/session-management.html) and [CSRF protection](https://docs.spring.io/spring-security/reference/6.5/servlet/exploits/csrf.html).

## Frontend and full-stack startup (Milestone 4)

The separate `frontend/` app uses Next.js App Router, TypeScript, Tailwind 4, source-owned shadcn/ui-style Radix components, Lucide, Recharts, React Hook Form, Zod and TanStack Query. Fonts are served locally from the DM Sans package. Dashboard, Transactions, Categories, Budgets and Settings support mobile navigation and light/dark/system themes.

### Start both processes

1. Start MySQL and Spring Boot using **Run locally** above, with Java 21 and `SERVER_PORT=8081`. Keep that terminal running.
2. In another PowerShell terminal at the repository root, use **Node.js 24 LTS** (supported engine: >=22.13.0). Check `node --version` and `npm --version`. If using the already downloaded, ignored local SDK:

```powershell
$nodeDirectory = (Resolve-Path '.tools/node-v24.22.3-win-x64').Path
$env:Path = "$nodeDirectory;$env:Path"
node --version
Set-Location frontend
npm ci
if (-not (Test-Path .env.local)) { Copy-Item .env.example .env.local }
npm run dev
```

With an installed Node 24, skip the first two lines. The local SDK is a convenience, not a tracked dependency. Open **http://127.0.0.1:3000**, register an account and sign in. Registration seeds your own categories; it does not claim older quarantined records. Keep the same hostname throughout. New accounts start with empty transactions/budgets.

`frontend/.env.local` contains server-only `BACKEND_URL=http://127.0.0.1:8081`; change it if the backend port changes. Optional `FRONTEND_ORIGIN=http://127.0.0.1:3000` pins the allowed browser origin. Restart Next after changing environment variables. No database password belongs in frontend configuration, and BACKEND_URL is deliberately not NEXT_PUBLIC.

For a local production build, run `npm run build` then `npm start` inside frontend. These commands also bind to loopback. A running Next Node server is required for the API proxy; a static export cannot provide it. Stop both terminals with Ctrl+C.

### API communication and session safety

`src/lib/api.ts` sends relative `/api/...` requests with credentials. The Next route `src/app/api/[...path]/route.ts` calls `src/lib/proxy.ts`, which forwards only allowlisted endpoints to the configured Spring backend, carrying cookies and the CSRF header. It relays every Set-Cookie response, rejects foreign browser origins for writes, uses no-store, and returns a useful 503 if Spring is unavailable. Spring remains responsible for authentication, ownership, CSRF validation and financial calculations. Default backend CORS can stay empty: the browser calls its own Next origin.

CSRF is fetched into memory before writes and refreshed after login/logout. A stale-token error clears it and asks the user to retry; financial writes are never automatically replayed. Protected 401s clear cached user data and redirect to login. Invalid login/current-password errors stay on the form. Auth cookies remain HttpOnly; passwords and auth/CSRF tokens are never stored in localStorage. Only theme preference is persisted there.

Query keys contain the authenticated user's ID. Login/logout/account expiry clear the cache; mutations invalidate that owner's finance queries so dashboard totals, transactions, categories and budget progress refresh together.

### Connected endpoints

| Feature | Existing Spring endpoints used |
| --- | --- |
| Authentication/profile | GET /api/v1/auth/csrf, POST /api/v1/auth/register, POST /api/v1/auth/login, POST /api/v1/auth/logout, GET /api/v1/auth/me, PUT /api/v1/users/me |
| Transactions | GET/POST /api/transactions, PUT/DELETE /api/transactions/{id} |
| Categories | GET/POST /api/categories, PUT/DELETE /api/categories/{id} |
| Budgets | GET/POST /api/budgets, PUT/DELETE /api/budgets/{id} |
| Dashboard | GET /api/dashboard/summary, /monthly, /spending-by-category, /recent-transactions, /budget-progress |

Transaction lists retain all existing filters and add optional `search` (literal case-insensitive description substring, max 255 characters), `sortBy` (`id`, `date`, `amount`, `description`, `type`) and `direction` (`ASC`/`DESC`). Defaults remain id/DESC. Search and sorting happen before pagination and always include the owner predicate. Unsupported values return 400.

Amounts remain BigDecimal in Spring. Forms submit exact decimal strings; lossless JSON parsing preserves response cents, including amounts too large for binary JavaScript numbers. MYR formatting uses Intl.NumberFormat; Number conversions are limited to chart geometry. Totals, savings rate, category percentages and budget statuses come from the backend. Category icons are presentational because the backend has no icon/color fields.

### Frontend checks and real browser tests

From `frontend/`:

```powershell
npm run lint
npm run typecheck
npm test
npm run build
```

Unit/component tests cover form validation, exact monetary values, API errors/CSRF, proxy cookie/origin rules, navigation, budget progress, and dashboard loading/errors. Mocked dependencies exist only inside these tests.

Playwright tests call the real app and create synthetic accounts/financial records. **Use a separate test database and separate backend process**, never your personal database. Create an empty `fintrack_browser_test` schema and grant your application user access using the MySQL instructions above. In the terminal that starts the test backend, set:

```powershell
$env:DB_NAME = 'fintrack_browser_test'
$env:SERVER_PORT = '8082'
# Keep JAVA_HOME and matching DB_USERNAME/DB_PASSWORD from local setup.
.\mvnw.cmd spring-boot:run
```

In a second terminal, start the test frontend:

```powershell
Set-Location frontend
$env:BACKEND_URL = 'http://127.0.0.1:8082'
$env:FRONTEND_ORIGIN = 'http://127.0.0.1:3001'
npm run dev -- --port 3001
```

In a third terminal:

```powershell
Set-Location frontend
$env:PLAYWRIGHT_BASE_URL = 'http://127.0.0.1:3001'
npm run test:e2e
```

Windows tests use installed Microsoft Edge by default. Set `PLAYWRIGHT_CHANNEL=chrome` to use installed Chrome; on systems without either, run `npx playwright install chromium` and leave the channel unset on non-Windows. Screenshots/traces and HTML reports go to ignored test-results/playwright-report. The suite leaves synthetic test accounts in its dedicated database. Stop test servers afterwards and remove temporary shell overrides before returning to your normal database.

Milestone 4 verification: **149 backend tests passed on H2 and 149 on Docker MySQL 8.0; 37 frontend tests and five real browser tests passed**. ESLint, TypeScript and the Next production build passed. Browser checks exercised registration/login, transaction/category/budget CRUD, search/sorting, budget warnings/exceeded states, dashboard updates, profile/logout, CSRF rejection, mobile layout, expired sessions and account-cache isolation. Screenshots were checked in light/dark and mobile layouts. MySQL checks used isolated schemas and left the application database unchanged. No Git staging, commits or pushes were performed.

### Frontend troubleshooting

- Next reports 503: start Spring, confirm BACKEND_URL and port, and restart Next after env changes.
- Java reports class version 65 versus 61: Maven is running Java 17; select JAVA_HOME for Java 21 and check `mvnw.cmd -version`.
- Protected pages redirect to login: sessions expired or Spring restarted. Sign in again; older anonymous API links correctly return 401.
- Write fails with CSRF 403: retry after the client refreshes its cached token. Do not disable CSRF or replay payments automatically.
- Empty account: choose the transaction/budget month and check filters. Legacy NULL-owner rows remain quarantined.
- Cannot delete a category: delete its transactions/budgets first. Referenced-category conflicts are shown in the confirmation dialog.
- Keep env files, node_modules, .next, next-env.d.ts, TypeScript build info, browser reports and test screenshots out of Git. Commit only the placeholder .env.example.

## Milestone 5: advanced features and deployment preparation

The app now includes Savings goals and Analytics navigation, allocation history, safe CSV download, saved theme/MYR display settings and password changes. See [final architecture and API/schema overview](docs/ARCHITECTURE.md), [deployment options and procedure](docs/DEPLOYMENT.md), and [security review](docs/SECURITY_REVIEW.md).

Savings goals track allocations only: contributing/withdrawing does **not** change transaction balance or budget spending. Progress, remaining amount and completion are calculated by Java BigDecimal. Withdrawals cannot exceed saved funds; concurrent writes lock the goal. Goal deletion removes its history after confirmation.

Settings saves Light/Dark/System and RM/MYR display preference to the account. MYR remains the only monetary currency; there is no exchange-rate conversion. Password changes require the current password, a different strong new password and sign out all sessions. Sign in again afterwards.

Transactions offers **Export CSV**, applying the current search/category/type/date filters to all matching owned records, beyond the visible page. Text is quoted and protected against spreadsheet formula prefixes; amounts use exact cents, dates are ISO, encoding is UTF-8 with BOM. Analytics includes monthly income/expenses, savings trends, highest expense categories, budget utilization and prior-month comparisons, using backend data.

### Run the complete app

Use the existing Run locally and Frontend startup sections: Java 21/Spring on 8081, Docker MySQL on 3307, Node 24/Next on 3000. Stop the backend before Maven replaces its JAR on Windows. Normal startup applies V5/V6 automatically; back up important data first. Applied V1-V4 are unchanged.

Frontend npm scripts now check Node >=22.13 before dev/build/test/lint/start, explaining how to select Node 24 instead of failing inside Tailwind. Keep BACKEND_URL at http://127.0.0.1:8081 for local use. Production-only templates under deploy/ must not be used as local credentials.

For a production build while a development server is running, use a separate output directory:

```powershell
$env:FINTRACK_BUILD_DIR = '.next-verify'
npm --prefix frontend run build
# Keep that variable set for npm --prefix frontend start.
# Unset it when returning to the ordinary development output:
Remove-Item Env:FINTRACK_BUILD_DIR -ErrorAction SilentlyContinue
```

The normal build also generates standalone output for the frontend Docker image. Do not expose the local server publicly or enable production configuration without its HTTPS/TLS/secret requirements.

### Expanded verification

Run Java tests with Java 21, then frontend lint/typecheck/test/build with Node 24 as documented above. Playwright now runs both the original finance workflows and the savings/CSV/preferences/password workflow. It creates synthetic accounts only: point it at a separate test backend/schema, using the earlier three-terminal instructions. Never point browser tests at your personal database.

The new V4-to-V6 preservation test uses a **fourth fresh empty schema**, separate from API and earlier migration schemas:

```sql
CREATE DATABASE fintrack_advanced_migration_test_run1;
GRANT ALL PRIVILEGES ON fintrack_advanced_migration_test_run1.* TO 'fintrack'@'%';
```

```powershell
$env:ADVANCED_MIGRATION_TEST_DB_URL = 'jdbc:mysql://127.0.0.1:3307/fintrack_advanced_migration_test_run1?connectionTimeZone=UTC'
# TEST_DB_USERNAME/TEST_DB_PASSWORD and other isolated URLs follow the earlier MySQL section.
.\mvnw.cmd verify
Remove-Item Env:ADVANCED_MIGRATION_TEST_DB_URL -ErrorAction SilentlyContinue
```

Use a new empty migration schema for each run. Tests refuse database names without _test and never reset the working volume. Logs/reports/SDKs/test databases and backup contents are not source files.

### Deployment and limitations

Dockerfiles and development/production profiles are prepared; no hosting platform has been selected. Review Vercel versus containers, env/secret handling, HTTPS, health checks, migration sequencing and backup/restore in [DEPLOYMENT.md](docs/DEPLOYMENT.md) before approving any deployment.

Sessions remain in-memory and require a deliberate scaling strategy. Public hosting also needs gateway abuse controls, real TLS/database trust, a supported dependency baseline and current image/JVM scanning, monitoring and verified backups. Password recovery/email verification, automatic savings transfers and currency conversion are not implemented.


### Milestone 5 verification results (2026-11-29)

| Check | Executed result |
| --- | --- |
| Java 21 H2 suite | 168 passed, zero failures/errors/skips |
| Docker MySQL 8 suite + three isolated migration scenarios | 168 passed, zero failures/errors/skips |
| Vitest unit/component/API tests | 44 passed |
| Playwright against real Spring/MySQL and standalone Next | 6 passed |
| ESLint / TypeScript | Passed |
| Maven executable JAR / Next production build | Passed |
| Java and Next Docker image builds | Passed |
| Local container runtime smoke | Health, frontend and stylesheet 200; valid-origin registration reaches validation (400 for empty body), foreign origin 403; both runtimes non-root |
| Production frontend npm audit | Zero known vulnerabilities reported |

Verification used four dedicated MySQL test schemas. The application database stayed unchanged during these tests. Before restoring local startup, an ignored SQL backup was created; normal V5/V6 migration then preserved all existing finance and core user records. The local backend was restored on port 8081. No personal financial rows were created or deleted by verification.

The production start script now launches Next's standalone server and copies its static assets, supports --port and FINTRACK_BUILD_DIR, and defaults to loopback. Temporary browser/container servers were stopped; the ordinary local backend remains available.

See [the eight proposed commits with exact PowerShell commands](docs/MILESTONE_5_COMMITS.md). No staging, commits, pushes, cloud resources or deployment were executed.
