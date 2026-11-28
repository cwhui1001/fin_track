import { test, expect, type Page } from "@playwright/test";
import { randomUUID } from "node:crypto";

const password = "TestOnly!9Aa-" + randomUUID();
async function registerAndLogin(page: Page) {
  const email = "e2e-" + randomUUID() + "@example.test";
  await page.goto("/register");
  await page.getByLabel("Full name").fill("FinTrack Tester");
  await page.getByLabel("Email address").fill(email);
  await page.getByLabel("Password", { exact: true }).fill(password);
  await page.getByLabel("Confirm password").fill(password);
  await page.getByRole("button", { name: "Create account", exact: true }).click();
  await expect(page).toHaveURL(/\/login\?registered=1/);
  await page.getByLabel("Email address").fill(email);
  await page.getByLabel("Password", { exact: true }).fill(password);
  await page.getByRole("button", { name: "Sign in", exact: true }).click();
  await expect(page).toHaveURL(/\/dashboard$/);
  await expect(page.getByRole("heading", { name: "Your money, at a glance." })).toBeVisible();
  return email;
}
async function navigate(page: Page, name: string) {
  await page.getByRole("navigation", { name: "Main navigation" }).getByRole("link", { name, exact: true }).click();
  await expect(page.getByRole("heading", { name, exact: true })).toBeVisible();
}
async function confirmDelete(page: Page) {
  const dialog = page.getByRole("alertdialog");
  await dialog.getByRole("button", { name: "Delete", exact: true }).click();
  await expect(dialog).not.toBeVisible();
}
test("protected navigation and login form validation", async ({ page }) => {
  await page.goto("/transactions");
  await expect(page).toHaveURL(/\/login\?next=/);
  await page.getByRole("button", { name: "Sign in", exact: true }).click();
  await expect(page.getByText("Enter your email.")).toBeVisible();
  await expect(page.getByText("Enter your password.")).toBeVisible();
});
test("real cookie-authenticated finance CRUD, dashboard refresh, settings and logout", async ({ page }, info) => {
  const errors: string[] = [];
  page.on("pageerror", error => errors.push(error.message));
  const email = await registerAndLogin(page);
  const category = "E2E dining " + randomUUID().slice(0, 6);
  const updatedCategory = category + " updated";
  const description = "E2E lunch " + randomUUID().slice(0, 6);

  await navigate(page, "Categories");
  await page.getByRole("button", { name: "Create category", exact: true }).click();
  let dialog = page.getByRole("dialog");
  await dialog.getByLabel("Category name").fill(category);
  await dialog.getByRole("button", { name: "Create category", exact: true }).click();
  await expect(dialog).not.toBeVisible();
  await page.getByRole("button", { name: "Edit " + category, exact: true }).click();
  dialog = page.getByRole("dialog");
  await dialog.getByLabel("Category name").fill(updatedCategory);
  await dialog.getByRole("button", { name: "Save changes", exact: true }).click();
  await expect(dialog).not.toBeVisible();
  await expect(page.getByRole("heading", { name: updatedCategory, exact: true })).toBeVisible();

  await navigate(page, "Transactions");
  await page.getByRole("button", { name: "Add transaction", exact: true }).click();
  dialog = page.getByRole("dialog");
  await dialog.getByLabel("Description").fill(description);
  await dialog.getByLabel("Amount").fill("125.50");
  await dialog.getByLabel("Category", { exact: true }).selectOption({ label: updatedCategory });
  await dialog.getByLabel("Date", { exact: true }).fill("2026-11-15");
  await dialog.getByRole("button", { name: "Add transaction", exact: true }).click();
  await expect(dialog).not.toBeVisible();
  await expect(page.getByRole("row").filter({ hasText: description })).toContainText("125.50");
  await page.getByLabel("Search transactions").fill(description);
  await expect(page.getByRole("row").filter({ hasText: description })).toBeVisible();
  await page.getByLabel("Sort transactions").selectOption("amount:DESC");

  await navigate(page, "Budgets");
  await page.getByLabel("Selected month").fill("2026-11");
  await page.getByRole("button", { name: "Create budget", exact: true }).first().click();
  dialog = page.getByRole("dialog");
  await dialog.getByLabel("Expense category").selectOption({ label: updatedCategory });
  await dialog.getByLabel("Month", { exact: true }).fill("2026-11");
  await dialog.getByLabel("Monthly limit").fill("100");
  await dialog.getByRole("button", { name: "Create budget", exact: true }).click();
  await expect(dialog).not.toBeVisible();
  await expect(page.getByText("Over budget", { exact: true })).toBeVisible();
  await page.getByRole("button", { name: "Edit " + updatedCategory + " budget", exact: true }).click();
  dialog = page.getByRole("dialog"); await dialog.getByLabel("Monthly limit").fill("200");
  await dialog.getByRole("button", { name: "Save changes", exact: true }).click(); await expect(dialog).not.toBeVisible();
  await expect(page.getByText("On track", { exact: true })).toBeVisible();
  await page.getByRole("button", { name: "Edit " + updatedCategory + " budget", exact: true }).click();
  dialog = page.getByRole("dialog"); await dialog.getByLabel("Monthly limit").fill("100");
  await dialog.getByRole("button", { name: "Save changes", exact: true }).click(); await expect(dialog).not.toBeVisible();

  await navigate(page, "Transactions");
  await page.getByRole("button", { name: "Edit " + description, exact: true }).click();
  dialog = page.getByRole("dialog"); await dialog.getByLabel("Amount").fill("80");
  await dialog.getByRole("button", { name: "Save changes", exact: true }).click(); await expect(dialog).not.toBeVisible();
  await navigate(page, "Budgets"); await page.getByLabel("Selected month").fill("2026-11");
  await expect(page.getByText("Approaching limit", { exact: true })).toBeVisible();
  await expect(page.getByText("80%", { exact: true })).toBeVisible();

  await page.getByRole("navigation", { name: "Main navigation" }).getByRole("link", { name: "Dashboard", exact: true }).click();
  await page.getByLabel("Selected month").fill("2026-11");
  await expect(page.getByText("Monthly expenses", { exact: true }).locator("../..")).toContainText("80.00");
  await page.getByRole("button", { name: "Add transaction", exact: true }).first().click();
  dialog = page.getByRole("dialog");
  await dialog.getByLabel("Description").fill("E2E salary");
  await dialog.getByLabel("Amount").fill("2000");
  await dialog.getByLabel("Type", { exact: true }).selectOption("INCOME");
  await dialog.getByLabel("Category", { exact: true }).selectOption({ label: "Salary" });
  await dialog.getByLabel("Date", { exact: true }).fill("2026-11-01");
  await dialog.getByRole("button", { name: "Add transaction", exact: true }).click(); await expect(dialog).not.toBeVisible();
  await expect(page.getByText("Monthly income", { exact: true }).locator("../..")).toContainText("2,000.00");
  await expect(page.getByRole("img", { name: "Monthly income and expenses chart" })).toBeVisible();
  await expect(page.locator("[data-sonner-toast]")).toHaveCount(0);
  await page.screenshot({ path: info.outputPath("dashboard-light.png"), fullPage: true, animations: "disabled" });
  await page.getByRole("button", { name: "Toggle light and dark theme" }).click();
  await expect(page.locator("html")).toHaveClass(/dark/);
  await page.waitForTimeout(1_000); // Let Recharts finish its JavaScript animation before visual inspection.
  await page.screenshot({ path: info.outputPath("dashboard-dark.png"), fullPage: true, animations: "disabled" });
  await page.getByRole("button", { name: "Toggle light and dark theme" }).click();

  await navigate(page, "Categories");
  await page.getByRole("button", { name: "Delete " + updatedCategory, exact: true }).click();
  await page.getByRole("alertdialog").getByRole("button", { name: "Delete", exact: true }).click();
  await expect(page.getByRole("alertdialog").getByText(/Cannot delete a category used/)).toBeVisible();
  await page.getByRole("alertdialog").getByRole("button", { name: "Cancel" }).click();

  await navigate(page, "Transactions");
  await page.getByRole("button", { name: "Delete " + description, exact: true }).click(); await confirmDelete(page);
  await page.getByRole("button", { name: "Delete E2E salary", exact: true }).click(); await confirmDelete(page);
  await navigate(page, "Budgets"); await page.getByLabel("Selected month").fill("2026-11");
  await page.getByRole("button", { name: "Delete " + updatedCategory + " budget", exact: true }).click(); await confirmDelete(page);
  await navigate(page, "Categories");
  await page.getByRole("button", { name: "Delete " + updatedCategory, exact: true }).click(); await confirmDelete(page);
  await expect(page.getByRole("heading", { name: updatedCategory, exact: true })).not.toBeVisible();

  await navigate(page, "Settings");
  await page.getByLabel("Full name").fill("Updated Tester");
  await page.getByLabel("Email address").fill(email);
  await page.getByLabel("Current password", { exact: true }).fill(password);
  await page.getByRole("button", { name: "Save changes", exact: true }).click();
  await expect(page.getByText("Profile updated", { exact: true })).toBeVisible();
  await page.getByRole("button", { name: "Sign out", exact: true }).click();
  await expect(page).toHaveURL(/\/login$/);
  await page.goto("/transactions"); await expect(page).toHaveURL(/\/login\?next=/);
  expect(errors).toEqual([]);
});
test("proxy retains backend CSRF/authentication protections", async ({ request }) => {
  const csrf = await request.get("/api/v1/auth/csrf"); expect(csrf.ok()).toBeTruthy();
  const token = await csrf.json();
  expect((await request.get("/api/transactions")).status()).toBe(401);
  expect((await request.post("/api/v1/auth/login", { data: { email: "missing@example.test", password } })).status()).toBe(403);
  const blocked = await request.post("/api/v1/auth/login", { headers: { Origin: "https://evil.example", [token.headerName]: token.token }, data: { email: "missing@example.test", password } });
  expect(blocked.status()).toBe(403);
  const failed = await request.post("/api/v1/auth/login", { headers: { [token.headerName]: token.token }, data: { email: "missing@example.test", password } });
  expect(failed.status()).toBe(401);
});
test("mobile navigation, responsive layout and expired sessions", async ({ page, context }, info) => {
  await page.setViewportSize({ width: 390, height: 844 });
  await registerAndLogin(page);
  await page.getByRole("button", { name: "Open navigation" }).click();
  const menu = page.getByRole("dialog");
  await expect(menu.getByRole("link", { name: "Transactions", exact: true })).toBeVisible();
  await menu.getByRole("link", { name: "Transactions", exact: true }).click();
  await expect(menu).not.toBeVisible();
  await expect(page.getByRole("heading", { name: "Transactions", exact: true })).toBeVisible();
  expect(await page.evaluate(() => document.documentElement.scrollWidth <= innerWidth)).toBeTruthy();
  await page.screenshot({ path: info.outputPath("mobile-transactions.png"), fullPage: true, animations: "disabled" });
  const csrf = await context.request.get("/api/v1/auth/csrf");
  const token = await csrf.json();
  expect((await context.request.post("/api/v1/auth/logout", { headers: { [token.headerName]: token.token } })).status()).toBe(204);
  await page.reload();
  await expect(page).toHaveURL(/\/login/);
});

test("changing accounts clears cached financial information", async ({ page }) => {
  await registerAndLogin(page);
  await page.getByRole("button", { name: "Add transaction", exact: true }).first().click();
  const dialog = page.getByRole("dialog");
  await dialog.getByLabel("Description").fill("Private account A expense");
  await dialog.getByLabel("Amount").fill("77.77");
  await dialog.getByLabel("Category", { exact: true }).selectOption({ label: "Food & Drinks" });
  await dialog.getByRole("button", { name: "Add transaction", exact: true }).click();
  await expect(dialog).not.toBeVisible();
  await expect(page.getByText("Monthly expenses", { exact: true }).locator("../..")).toContainText("77.77");
  await page.getByRole("button", { name: "Account menu" }).click();
  await page.getByRole("menuitem", { name: "Sign out", exact: true }).click();
  await expect(page).toHaveURL(/\/login$/);
  await registerAndLogin(page);
  await expect(page.getByText("Monthly expenses", { exact: true }).locator("../..")).toContainText("0.00");
  await expect(page.getByText("Private account A expense", { exact: true })).not.toBeVisible();
  await expect(page.getByText("Nothing recorded this month", { exact: true })).toBeVisible();
});
