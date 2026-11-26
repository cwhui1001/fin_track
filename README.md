# FinTrack — Milestone 1

Local personal finance REST API using Java 21, Spring Boot 3.5.7, Maven, Spring Data JPA, MySQL 8, and Flyway. No frontend, authentication, budgets, reports, or other future milestones are included.

## Requirements

- JDK 21; set `JAVA_HOME` to its installation directory (the Maven wrapper uses this).
- Internet access on the first build to download Maven and dependencies.
- MySQL 8.0.16+ (CHECK constraint enforcement), or Docker Compose to run the provided database.

The Maven wrapper removes the need to install Maven separately. Use `./mvnw` on macOS/Linux in place of `./mvnw.cmd` below.

## Start MySQL

Copy `.env.example` to `.env`, replace both placeholder passwords, and run:

```powershell
Copy-Item .env.example .env
# Edit .env before starting the database.
docker compose up -d --wait
```

Compose reads `.env`; Spring Boot does **not** automatically read it. Set the matching application credentials in your shell:

```powershell
$env:DB_USERNAME = 'fintrack'
$env:DB_PASSWORD = 'the-password-you-set-in-dotenv'
# Optional: DB_HOST (127.0.0.1), DB_PORT (3306), DB_NAME (fintrack).
./mvnw.cmd spring-boot:run
```

On macOS/Linux, use `export DB_USERNAME=fintrack` and `export DB_PASSWORD='your-password'`, then `./mvnw spring-boot:run`.

For an existing MySQL installation, create a `fintrack` database and a dedicated database user with schema privileges on that database (including CREATE/ALTER for Flyway). Set the same environment variables. Never use the database root account for the application. Flyway creates the schema on startup; Hibernate validates it instead of creating or modifying tables.

Database data persists in the Compose named volume. Changing `.env` does not change credentials in an already initialized MySQL volume. Use the original credentials or update them through MySQL. `docker compose down` stops the database and retains data.

## Local-only boundary

The API binds to `127.0.0.1:8080` and the Compose database port binds to `127.0.0.1:3306`. Authentication and ownership checks belong to Milestone 3. Do not deploy this milestone, override its bind address, add a public reverse proxy/tunnel, or expose it on a shared machine with sensitive data. Other processes on the same computer can access this unauthenticated API. No cross-origin browser access is configured.

## API

All endpoints are under `http://127.0.0.1:8080/api/transactions`.

| Method | Path | Result |
| --- | --- | --- |
| POST | `/api/transactions` | 201 with created transaction and Location header |
| GET | `/api/transactions?page=0&size=20` | 200 with paginated results, newest ID first |
| GET | `/api/transactions/{id}` | 200 or 404 |
| PUT | `/api/transactions/{id}` | Full replacement; 200 or 404 |
| DELETE | `/api/transactions/{id}` | 204 or 404 |

Create or replace body:

```json
{
  "description": "Groceries",
  "amount": 42.50,
  "type": "EXPENSE",
  "transactionDate": "2026-11-07"
}
```

Amounts must be positive, with at most 17 integer digits and two decimal places. Use positive amounts for both `INCOME` and `EXPENSE`; the type supplies the direction. Descriptions must be nonblank and at most 255 characters before trimming. Dates use ISO `YYYY-MM-DD`. All four fields are required for POST and PUT. Unknown JSON fields are rejected. This milestone assumes one implicit currency and does not convert currencies. Future dates are allowed.

List results have `content`, `page`, `size`, `totalElements`, and `totalPages`. Page numbers start at zero; size is 1–100. IDs must be positive. Validation and malformed input return 400. Errors use `application/problem+json`, with `status`, `title`, `detail`, and `instance`; body validation also includes an `errors` field map. Internal errors return a generic message without database details or request bodies.

Verify in PowerShell:

```powershell
$body = @{description='Groceries'; amount=42.50; type='EXPENSE'; transactionDate='2026-11-07'} | ConvertTo-Json
$created = Invoke-RestMethod http://127.0.0.1:8080/api/transactions -Method Post -ContentType 'application/json' -Body $body
Invoke-RestMethod "http://127.0.0.1:8080/api/transactions/$($created.id)"
Invoke-RestMethod 'http://127.0.0.1:8080/api/transactions?page=0&size=20'
Invoke-RestMethod "http://127.0.0.1:8080/api/transactions/$($created.id)" -Method Put -ContentType 'application/json' -Body $body
Invoke-RestMethod "http://127.0.0.1:8080/api/transactions/$($created.id)" -Method Delete
```

## Test and package

```powershell
./mvnw.cmd clean verify
java -jar target/fintrack-0.0.1-SNAPSHOT.jar
```

The test suite uses JUnit 5, Mockito, MockMvc, and an isolated in-memory H2 database in MySQL compatibility mode. It starts the full Spring context, runs the real Flyway migration, validates JPA mappings, and tests HTTP handling and persistence without requiring MySQL or application database credentials. H2 tests do not prove MySQL compatibility.

To run the integration tests against actual MySQL, first create a **dedicated empty test database**, grant the test user schema privileges, and set:

```powershell
$env:TEST_DB_URL = 'jdbc:mysql://127.0.0.1:3306/fintrack_test?connectionTimeZone=UTC'
$env:TEST_DB_USERNAME = 'fintrack_test'
$env:TEST_DB_PASSWORD = 'your-test-password'
./mvnw.cmd test
```

These tests delete all transactions from the configured test database before each test. Never point `TEST_DB_URL` at your application database. Unset the `TEST_DB_*` variables to return to H2. Test reports are in `target/surefire-reports`.

## Troubleshooting

- Java release errors: check `./mvnw.cmd -version` and `JAVA_HOME`; use JDK 21.
- Missing `DB_USERNAME` or `DB_PASSWORD`: set them in the shell that starts the application.
- Connection refused/access denied: check database readiness, port, database name, and matching credentials.
- Flyway checksum mismatch: do not edit an applied migration; add a new migration instead.
- HTTP 400: check required fields, decimal scale, enum spelling, date format, and positive IDs.
- Port 8080 in use: stop the other process or set `SERVER_PORT`; retain the loopback address.

See [docs/LEARNING_GUIDE.md](docs/LEARNING_GUIDE.md) for the architecture and Java/Spring concepts.
