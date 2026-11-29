# Deployment preparation

Nothing has been deployed, pushed, purchased or provisioned. Choose a hosting approach after reviewing operational needs and cost; these files do not select a paid platform.

## Options and trade-offs

| Approach | Benefits | Trade-offs |
| --- | --- | --- |
| Vercel for frontend + Docker Java host + managed MySQL | Managed Next builds/CDN; independently managed Java/database | Three services, cross-service latency, function duration/response limits for CSV, careful runtime secrets and TLS setup |
| Two containers behind one HTTPS gateway + managed MySQL | Predictable same-origin networking, straightforward session cookies and streamed export | You operate container updates, gateway TLS/rate limits, monitoring and capacity |
| Single server with containers/MySQL | Simple development or small controlled installation | You own backups, restores, TLS, uptime and database maintenance; no managed database durability |

Next supports Node/Docker hosting and standalone output: [official deployment guide](https://nextjs.org/docs/app/getting-started/deploying). Vercel proxy/export timeouts and response limits depend on its current plan: review [function limits](https://vercel.com/docs/functions/limitations) before selecting it. This application needs a Node server; static export cannot run the API proxy.

## Build locally, without publishing

Run Maven/frontend tests first (README). Then:

```powershell
docker build -t fintrack-backend:local .
docker build -t fintrack-frontend:local frontend
```

Builds run on local Docker. Runtime images run as non-root and contain health checks. The backend image uses Java 21; frontend uses Node 24 standalone output. Build stages skip duplicate backend tests only after the separate test suite; image building is not evidence that tests passed. No credentials/env files enter either build context. For reproducible releases, pin reviewed image digests and scan both final images before deployment.

## Production configuration

Copy deploy/backend.env.example and deploy/frontend.env.example to untracked *.env files or enter values directly into your host's secret manager. Never commit real values.

Backend:
- SPRING_PROFILES_ACTIVE=prod; SERVER_ADDRESS defaults to 0.0.0.0 only in this profile, for container networking.
- DB_URL must be a MySQL JDBC URL with sslMode=VERIFY_IDENTITY. Use the managed service's CA/trust configuration; do not disable certificate/hostname verification to bypass startup failures.
- DB_USERNAME/DB_PASSWORD: dedicated database account, never root.
- FINTRACK_PROXY_SECRET: at least 32 random characters, same server-only value on Next. Placeholder/short values fail production startup.
- Secure/HttpOnly/SameSite=Lax session cookies are mandatory. The public site must be HTTPS.
- SESSION_TIMEOUT defaults to 30m. No SQL bind logging or infrastructure details are returned to users.
- CORS_ALLOWED_ORIGINS stays empty for the Next proxy. Set exact HTTPS origins only for deliberately supported direct clients.

Frontend:
- FINTRACK_DEPLOYMENT=production enables fail-closed deployment validation. The Docker runtime sets this automatically; set it explicitly on Vercel.
- FRONTEND_ORIGIN is the exact public HTTPS origin, without trailing slash or path.
- BACKEND_URL is a fixed server-only upstream origin. Use HTTPS for public links; plain HTTP is acceptable only on a private container network protected from external access.
- FINTRACK_PROXY_SECRET matches the backend and is never NEXT_PUBLIC. Incoming client secret/identity headers are not trusted.
- Vercel project root is frontend, Node 24, build npm run build, no static export. Configure runtime env values, not browser variables.
- Keep database credentials completely outside the frontend.

Terminate HTTPS at a trusted gateway and redirect HTTP there. Restrict direct backend ingress to the frontend/gateway where supported. Apply rate limits to auth and export endpoints at this boundary, request/body/connection limits and monitoring. Forwarding headers are not trusted by default. Response headers include nosniff, frame denial, referrer/permissions policy and production HSTS. A nonce-based CSP can be added with a reviewed Next rendering strategy; it is not implemented here.

Start with **one backend instance**: sessions are in-memory and restarts sign users out. Multiple replicas require shared session storage or sticky routing; database password versions invalidate old principals but do not provide shared session persistence.

## Migrations and release sequence

1. Back up the database and test restore into a separate schema.
2. Review V5/V6 against a staging copy. Never edit applied V1-V4, run Flyway clean, or reset the production volume.
3. Stop writes/enter a maintenance window. Run a single controlled application startup with migration privileges; Flyway validates/applies pending migrations before readiness succeeds. Startup fails on migration errors.
4. For steady state use a restricted runtime database user and already-applied schema. Do not allow independent rolling instances to race a schema/application compatibility change.
5. Deploy the tested frontend/backend build together; check readiness, register/login, CSRF, CRUD, goal history, export and logout using an approved synthetic account.
6. If application rollback is needed, keep forward-compatible migrations. Destructive down-migrations are not supplied; restore a verified backup only through an approved recovery procedure.

Health: GET /api/health/live is process liveness; /api/health/ready also checks database connectivity. Both return status only, with no credentials, schema names or dependency versions. Readiness does not prove rate limiting, backup durability, HTTPS or all application workflows.

## Backup and restore considerations

Use managed encrypted backups and point-in-time recovery where available. Define retention, recovery point/time targets and access control; run periodic restore drills into isolated databases. Export files contain private financial data and require equivalent access protection.

For local Docker backup, avoid PowerShell text redirection changing SQL encoding. Create a dump inside the container, then copy its bytes:

```powershell
New-Item -ItemType Directory -Force backups | Out-Null
docker compose exec -T mysql sh -c 'export MYSQL_PWD="$MYSQL_PASSWORD"; exec mysqldump -u"$MYSQL_USER" --single-transaction --no-tablespaces --set-gtid-purged=OFF --result-file=/tmp/fintrack-backup.sql "$MYSQL_DATABASE"'
$mysqlContainer = docker compose ps -q mysql
docker cp "${mysqlContainer}:/tmp/fintrack-backup.sql" backups/fintrack-backup.sql
```

The backups directory is ignored. Protect dump files and remove the temporary container copy after confirming the backup. Restore only into a separately created schema with deliberate administrator access; do not pipe a dump into the working database casually. Stop application writes before a planned restore, verify row counts/Flyway history/ownership constraints, and exercise login and financial totals afterwards.

## Release limitations

The configuration is prepared, not a claim of a deployed or certified service. Before public deployment, configure gateway abuse controls, verify real TLS/database trust, complete dependency/container vulnerability scanning, choose an actively supported Spring release/support arrangement, prove backup restoration, and select a session strategy. Password recovery/email verification and multi-currency conversion are not implemented. No cloud-specific credentials or resources are included.
