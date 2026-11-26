# FinTrack - Milestone 2

Personal finance REST API using Java 21, Spring Boot, Spring Data JPA, Maven, MySQL 8, and Flyway. Includes categorized transactions, monthly expense budgets, and real-data financial dashboards. Authentication and the frontend remain future milestones.

## Run locally

Requirements: JDK 21, Docker Compose (or MySQL 8.0.16+), and internet access for the first Maven build. The Maven wrapper supplies Maven 3.9.11.

Run commands from the repository directory. Set `JAVA_HOME` to JDK 21; the machine default may point to Java 17. A previously downloaded local SDK can be selected in PowerShell:

```powershell
$env:JAVA_HOME = (Resolve-Path '.tools/jdk-21.0.13.0.2+1').Path
```

Otherwise use the path to your installed JDK 21. Check it with `.\mvnw.cmd -version`.

For a new installation, copy `.env.example` to `.env` and replace both password placeholders. Keep an existing `.env`; do not overwrite your credentials.

```powershell
# Only if .env does not already exist:
Copy-Item .env.example .env
# Edit passwords before starting MySQL.
docker compose up -d --wait

$env:DB_USERNAME = 'fintrack'
$env:DB_PASSWORD = 'the-password-in-your-dotenv'
.\mvnw.cmd spring-boot:run
```

Compose reads `.env`; Spring Boot does not. Set the matching database credentials in the shell that starts Java. Optional variables: `DB_HOST` (127.0.0.1), `DB_PORT` (**3307**), `DB_NAME` (fintrack), and `SERVER_PORT` (8080). For an existing MySQL server, create the database and a dedicated user with schema privileges, then set the variables. Do not run the application as the database root user.

On macOS/Linux use `export JAVA_HOME=...`, `export DB_USERNAME=...`, `export DB_PASSWORD=...`, and `./mvnw spring-boot:run`.

The API binds to **127.0.0.1:8080**. Compose publishes MySQL at **127.0.0.1:3307 -> 3306**. This API is unauthenticated: keep it local, do not override its bind address or expose it through a tunnel/proxy, and do not deploy before authentication and ownership checks are implemented.

## Existing data and migrations

V1 is unchanged. On application startup, Flyway applies:

- `V2__add_categories.sql`: creates and seeds five income/eight expense categories; assigns existing income rows to **Other Income** and expense rows to **Other**, preserving IDs, descriptions, amounts, types, and dates; then makes categories mandatory.
- `V3__add_budgets.sql`: adds monthly budgets, positive limits, unique category/year/month constraints, and expense-category foreign keys.

New foreign keys enforce matching transaction/category types and expense-only budgets. Indexes cover category/date/type and year/month filtering. Hibernate remains at `ddl-auto: validate`; it never changes the schema.

Flyway migrations also run on an empty database. Do not edit applied migrations, reset the database, or delete Docker volumes. `docker compose down` retains the named data volume. Changing passwords in `.env` does not update credentials inside an initialized database.

## REST endpoints

Base URL: `http://127.0.0.1:8080`. POST returns 201 with a Location header, GET/PUT return 200, and DELETE returns 204. Missing records return 404. Validation failures return 400; duplicate records or attempts to delete/change the type of an in-use category return 409. Errors use `application/problem+json`; body validation includes an `errors` field map.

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

### PowerShell verification

```powershell
$base = 'http://127.0.0.1:8080'
$categories = Invoke-RestMethod "$base/api/categories?type=EXPENSE"
$categoryId = $categories[0].id
$body = @{description='Groceries'; amount=42.50; type='EXPENSE'; transactionDate='2026-11-07'; categoryId=$categoryId} | ConvertTo-Json
$transaction = Invoke-RestMethod "$base/api/transactions" -Method Post -ContentType 'application/json' -Body $body
Invoke-RestMethod "$base/api/transactions?categoryId=$categoryId&fromDate=2026-11-01&toDate=2026-11-30"
Invoke-RestMethod "$base/api/dashboard/summary?year=2026&month=11"
Invoke-RestMethod "$base/api/dashboard/monthly?year=2026"
Invoke-RestMethod "$base/api/dashboard/spending-by-category?year=2026&month=11"
Invoke-RestMethod "$base/api/dashboard/budget-progress?year=2026&month=11"
# Remove only the transaction created by this example when finished:
Invoke-RestMethod "$base/api/transactions/$($transaction.id)" -Method Delete
```

## Tests and packaging

```powershell
.\mvnw.cmd clean verify
java -jar target/fintrack-0.0.1-SNAPSHOT.jar
```

Default tests need no MySQL credentials: they use isolated in-memory H2 databases in MySQL mode, real Flyway migrations, schema validation, JUnit 5, Mockito, and MockMvc. Tests cover CRUD, validation, relationships, duplicate constraints, filters, money precision, budget thresholds, summaries, empty datasets, month/year/leap-day boundaries, and missing records. The migration test starts at V1, inserts old-format rows, upgrades, and checks preservation plus database constraints.

### Run against Docker MySQL

Use a **dedicated test database**, never `fintrack`. API tests delete budgets, transactions, and categories before each test and require MySQL database names containing `_test`.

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

Use a newly named, empty migration schema for each run: that test intentionally begins at V1 and does not reset or clean existing schemas. It uses `TEST_DB_USERNAME` and `TEST_DB_PASSWORD`. Afterwards unset test overrides to return to H2:

```powershell
Remove-Item Env:TEST_DB_URL,Env:TEST_DB_USERNAME,Env:TEST_DB_PASSWORD,Env:MIGRATION_TEST_DB_URL -ErrorAction SilentlyContinue
```

Reports are in `target/surefire-reports`. Milestone 2 verification on Java 21: 96 tests passed on H2 and 96 on Docker MySQL, with no failures/errors/skips. The application's database and Docker volume were not reset or migrated during isolated verification. A real HTTP smoke test of the packaged JAR also passed against the isolated MySQL schema: category/transaction/budget operations and all five dashboard routes.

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
