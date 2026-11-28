import { fireEvent, render, screen, waitFor } from "@testing-library/react";
import userEvent from "@testing-library/user-event";
import { QueryClient, QueryClientProvider } from "@tanstack/react-query";
import { beforeEach, describe, expect, it, vi } from "vitest";
import { LoginForm, RegisterForm } from "@/components/auth/auth-forms";
import { TransactionDialog } from "@/components/transactions/transaction-dialog";
import { AppShell } from "@/components/layout/app-shell";
import { api } from "@/lib/api";
import { expense, income, transaction, user } from "./fixtures";

const mocks = vi.hoisted(() => ({
  login: vi.fn(), logout: vi.fn(), router: { replace: vi.fn(), push: vi.fn() },
  auth: { user: null as unknown, loading: false, error: null, retry: vi.fn(), login: vi.fn(), logout: vi.fn() },
  invalidate: vi.fn().mockResolvedValue(undefined),
}));
vi.mock("next/navigation", () => ({ useRouter: () => mocks.router, usePathname: () => "/dashboard", useSearchParams: () => new URLSearchParams() }));
vi.mock("next-themes", () => ({ useTheme: () => ({ resolvedTheme: "light", theme: "light", setTheme: vi.fn() }) }));
vi.mock("@/components/auth/auth-provider", () => ({ useAuth: () => mocks.auth }));
vi.mock("@/hooks/use-finance", () => ({ useCategories: () => ({ data: [expense, income], isPending: false, isError: false }), useFinance: () => ({ invalidate: mocks.invalidate }) }));
function wrapper(children: React.ReactNode) {
  return render(<QueryClientProvider client={new QueryClient({ defaultOptions: { mutations: { retry: false } } })}>{children}</QueryClientProvider>);
}
beforeEach(() => { vi.clearAllMocks(); mocks.auth.user = null; mocks.auth.loading = false; mocks.auth.login = mocks.login; mocks.auth.logout = mocks.logout; });
describe("forms and navigation", () => {
  it("shows login validation and submits only valid credentials", async () => {
    const actor = userEvent.setup(); mocks.login.mockResolvedValue(user);
    render(<LoginForm />); await actor.click(screen.getByRole("button", { name: /sign in/i }));
    expect(await screen.findByText("Enter your email.")).toBeInTheDocument(); expect(mocks.login).not.toHaveBeenCalled();
    await actor.type(screen.getByLabelText("Email address"), user.email);
    await actor.type(screen.getByLabelText("Password", { exact: true }), "ValidPass123!");
    await actor.click(screen.getByRole("button", { name: /sign in/i }));
    await waitFor(() => expect(mocks.login).toHaveBeenCalledWith({ email: user.email, password: "ValidPass123!" }));
    expect(mocks.router.replace).toHaveBeenCalledWith("/dashboard");
  });
  it("validates registration confirmation without sending an invalid account", async () => {
    const register = vi.spyOn(api, "register").mockResolvedValue(user);
    const actor = userEvent.setup(); render(<RegisterForm />);
    await actor.type(screen.getByLabelText("Full name"), "Test");
    await actor.type(screen.getByLabelText("Email address"), user.email);
    await actor.type(screen.getByLabelText("Password", { exact: true }), "ValidPass123!");
    await actor.type(screen.getByLabelText("Confirm password"), "Mismatch123!");
    await actor.click(screen.getByRole("button", { name: /create account/i }));
    expect(await screen.findByText("Passwords don't match.")).toBeInTheDocument(); expect(register).not.toHaveBeenCalled();
    register.mockRestore();
  });
  it("validates transaction fields and submits exact decimal strings", async () => {
    const save = vi.spyOn(api, "saveTransaction").mockResolvedValue(transaction);
    const actor = userEvent.setup(); const close = vi.fn(); wrapper(<TransactionDialog open onOpenChange={close} />);
    await actor.click(screen.getByRole("button", { name: "Add transaction" }));
    expect(await screen.findByText("Enter a description.")).toBeInTheDocument();
    expect(save).not.toHaveBeenCalled();
    await actor.type(screen.getByLabelText("Description"), "Lunch");
    await actor.type(screen.getByLabelText("Amount"), "12.34");
    await actor.selectOptions(screen.getByLabelText("Category", { exact: true }), String(expense.id));
    fireEvent.change(screen.getByLabelText("Date", { exact: true }), { target: { value: "2026-11-07" } });
    await actor.click(screen.getByRole("button", { name: "Add transaction" }));
    await waitFor(() => expect(save).toHaveBeenCalledWith({ description: "Lunch", amount: "12.34", type: "EXPENSE", transactionDate: "2026-11-07", categoryId: 6 }, undefined));
    await waitFor(() => expect(close).toHaveBeenCalledWith(false));
    save.mockRestore();
  });
  it("includes all workspace navigation and redirects unauthenticated visitors", async () => {
    mocks.auth.user = user; const view = render(<AppShell><p>Private page</p></AppShell>);
    for (const name of ["Dashboard", "Transactions", "Categories", "Budgets", "Settings"]) expect(screen.getByRole("link", { name })).toBeInTheDocument();
    expect(screen.getByRole("link", { name: "Dashboard" })).toHaveAttribute("aria-current", "page");
    view.unmount(); mocks.auth.user = null; render(<AppShell><p>Private page</p></AppShell>);
    await waitFor(() => expect(mocks.router.replace).toHaveBeenCalledWith("/login?next=%2Fdashboard"));
    expect(screen.queryByText("Private page")).not.toBeInTheDocument();
  });
});
