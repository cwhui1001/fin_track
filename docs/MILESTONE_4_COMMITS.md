# Milestone 4 commit plan

Proposed only. No staging, commits or pushes were executed. Run from the repository root after reviewing the final diff. The initial index was empty; do not commit unrelated files if it changes.

These groups split the final milestone by responsibility; some shared imports are introduced by adjacent groups. Validate the complete sequence together.

Check first:

```powershell
git status --short
git diff
git diff --staged
```

All paths below are exact actual changed/new files, including this plan itself. No file needs partial-hunk staging: existing Java files contain only related search/sorting changes, and documentation changes belong together. PowerShell arrays preserve parentheses/brackets and avoid broad directory staging.

## 1. feat(transactions): support owner-scoped search and sorting

Add optional server-side literal description search and validated stable sorting, with five regression tests.

Exact files and commands:

```powershell
$commitFiles = @(
    'src/main/java/com/fintrack/transaction/TransactionController.java'
    'src/main/java/com/fintrack/transaction/TransactionFilter.java'
    'src/main/java/com/fintrack/transaction/TransactionService.java'
    'src/test/java/com/fintrack/transaction/TransactionSearchSortTest.java'
)
git add -- $commitFiles
git diff --staged --stat
git commit -m 'feat(transactions): support owner-scoped search and sorting'
```

## 2. feat(frontend): scaffold Next.js and reusable themed UI

Configure pinned dependencies, App Router tooling, emerald light/dark tokens, local font/icon, reusable UI/form/state components and generated-file exclusions.

Exact files and commands:

```powershell
$commitFiles = @(
    'frontend/.env.example'
    'frontend/.gitignore'
    'frontend/components.json'
    'frontend/eslint.config.mjs'
    'frontend/next.config.ts'
    'frontend/package-lock.json'
    'frontend/package.json'
    'frontend/postcss.config.mjs'
    'frontend/src/app/globals.css'
    'frontend/src/app/icon.svg'
    'frontend/src/components/common/confirm-delete.tsx'
    'frontend/src/components/common/form-field.tsx'
    'frontend/src/components/common/month-picker.tsx'
    'frontend/src/components/common/page-header.tsx'
    'frontend/src/components/common/pagination.tsx'
    'frontend/src/components/common/password-input.tsx'
    'frontend/src/components/common/states.tsx'
    'frontend/src/components/ui/alert-dialog.tsx'
    'frontend/src/components/ui/button.tsx'
    'frontend/src/components/ui/card.tsx'
    'frontend/src/components/ui/dialog.tsx'
    'frontend/src/components/ui/input.tsx'
    'frontend/src/lib/utils.ts'
    'frontend/tsconfig.json'
)
git add -- $commitFiles
git diff --staged --stat
git commit -m 'feat(frontend): scaffold Next.js and reusable themed UI'
```

## 3. feat(api): integrate typed session-aware finance client

Add allowlisted same-origin proxy, cookie/CSRF forwarding, runtime DTO validation, exact decimal formatting, form rules and owner-scoped query hooks.

Exact files and commands:

```powershell
$commitFiles = @(
    'frontend/src/app/api/[...path]/route.ts'
    'frontend/src/hooks/use-finance.ts'
    'frontend/src/lib/api.ts'
    'frontend/src/lib/contracts.ts'
    'frontend/src/lib/format.ts'
    'frontend/src/lib/proxy.ts'
    'frontend/src/lib/validation.ts'
)
git add -- $commitFiles
git diff --staged --stat
git commit -m 'feat(api): integrate typed session-aware finance client'
```

## 4. feat(auth): add protected workspace and account settings

Add login/registration, session-aware cache clearing, protected responsive shell, theme/query providers, profile editing, logout and recovery pages.

Exact files and commands:

```powershell
$commitFiles = @(
    'frontend/src/app/(app)/layout.tsx'
    'frontend/src/app/(app)/settings/page.tsx'
    'frontend/src/app/(auth)/layout.tsx'
    'frontend/src/app/(auth)/login/page.tsx'
    'frontend/src/app/(auth)/register/page.tsx'
    'frontend/src/app/error.tsx'
    'frontend/src/app/layout.tsx'
    'frontend/src/app/not-found.tsx'
    'frontend/src/app/page.tsx'
    'frontend/src/components/auth/auth-forms.tsx'
    'frontend/src/components/auth/auth-frame.tsx'
    'frontend/src/components/auth/auth-provider.tsx'
    'frontend/src/components/layout/app-shell.tsx'
    'frontend/src/components/providers.tsx'
    'frontend/src/components/settings/settings-page.tsx'
)
git add -- $commitFiles
git diff --staged --stat
git commit -m 'feat(auth): add protected workspace and account settings'
```

## 5. feat(transactions): add searchable transaction management UI

Add transaction CRUD dialogs/table, description search, type/category/date filters, server sorting, pagination and confirmed deletion.

Exact files and commands:

```powershell
$commitFiles = @(
    'frontend/src/app/(app)/transactions/page.tsx'
    'frontend/src/components/transactions/transaction-dialog.tsx'
    'frontend/src/components/transactions/transaction-table.tsx'
    'frontend/src/components/transactions/transactions-page.tsx'
)
git add -- $commitFiles
git diff --staged --stat
git commit -m 'feat(transactions): add searchable transaction management UI'
```

## 6. feat(finance): add category and monthly budget management

Add category CRUD/conflict handling and monthly budget CRUD with authoritative spending, remaining balance and warning/exceeded statuses.

Exact files and commands:

```powershell
$commitFiles = @(
    'frontend/src/app/(app)/budgets/page.tsx'
    'frontend/src/app/(app)/categories/page.tsx'
    'frontend/src/components/budgets/budget-dialog.tsx'
    'frontend/src/components/budgets/budget-progress.tsx'
    'frontend/src/components/budgets/budgets-page.tsx'
    'frontend/src/components/categories/categories-page.tsx'
)
git add -- $commitFiles
git diff --staged --stat
git commit -m 'feat(finance): add category and monthly budget management'
```

## 7. feat(dashboard): display live financial summaries and charts

Add month selection, real balance/income/expense/savings cards, Recharts, recent transactions and budget overview.

Exact files and commands:

```powershell
$commitFiles = @(
    'frontend/src/app/(app)/dashboard/page.tsx'
    'frontend/src/components/dashboard/charts.tsx'
    'frontend/src/components/dashboard/dashboard-page.tsx'
)
git add -- $commitFiles
git diff --staged --stat
git commit -m 'feat(dashboard): display live financial summaries and charts'
```

## 8. test(frontend): cover forms sessions and full-stack workflows

Add 37 Vitest unit/component cases and five real Playwright workflows, including proxy security, exact cents, responsive layout and account-cache isolation.

Exact files and commands:

```powershell
$commitFiles = @(
    'frontend/playwright.config.ts'
    'frontend/tests/api.test.ts'
    'frontend/tests/budget-progress.test.tsx'
    'frontend/tests/dashboard-state.test.tsx'
    'frontend/tests/e2e/fintrack.spec.ts'
    'frontend/tests/fixtures.ts'
    'frontend/tests/forms-navigation.test.tsx'
    'frontend/tests/proxy.test.ts'
    'frontend/tests/setup.ts'
    'frontend/tests/validation.test.ts'
    'frontend/vitest.config.ts'
)
git add -- $commitFiles
git diff --staged --stat
git commit -m 'test(frontend): cover forms sessions and full-stack workflows'
```

## 9. docs: document full-stack setup architecture and verification

Update run/test instructions and beginner learning guide; include this exact reviewable commit plan.

Exact files and commands:

```powershell
$commitFiles = @(
    'README.md'
    'docs/LEARNING_GUIDE.md'
    'docs/MILESTONE_4_COMMITS.md'
)
git add -- $commitFiles
git diff --staged --stat
git commit -m 'docs: document full-stack setup architecture and verification'
```

## Excluded files and checks

- Root .env and frontend .env.local/.env* must remain ignored. frontend/.env.example contains only local URL placeholders and is intentionally included.
- .tools/, target/, frontend/node_modules/, .next/, next-env.d.ts, *.tsbuildinfo, coverage/, test-results/ and playwright-report/ are generated/local artifacts and excluded.
- Existing database credentials were checked against candidate contents without printing their values; no candidate contains them. No private keys or credential files were found among proposed paths.
- No migrations changed. No generated frontend files or browser screenshots are proposed. Test fixture credentials are synthetic test-only values.
- Review git diff --staged before each commit if the index has changed since this plan. Do not use git add . or git commit -a.
