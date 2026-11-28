import { render, screen } from "@testing-library/react";
import { QueryClient, QueryClientProvider } from "@tanstack/react-query";
import { beforeEach, describe, expect, it, vi } from "vitest";
import { DashboardPage } from "@/components/dashboard/dashboard-page";
import { api } from "@/lib/api";
import { user } from "./fixtures";

vi.mock("@/components/auth/auth-provider", () => ({ useAuth: () => ({ user }) }));
vi.mock("@/hooks/use-finance", () => ({ useFinance: () => ({ prefix: [7, "finance"], enabled: true }) }));
vi.mock("@/components/dashboard/charts", () => ({ IncomeExpenseChart: () => <div>Chart</div>, SpendingChart: () => <div>Chart</div> }));
function mount() { return render(<QueryClientProvider client={new QueryClient({ defaultOptions: { queries: { retry: false } } })}><DashboardPage /></QueryClientProvider>); }
beforeEach(() => {
  vi.spyOn(api, "monthly").mockReturnValue(new Promise(() => {}));
  vi.spyOn(api, "spending").mockReturnValue(new Promise(() => {}));
  vi.spyOn(api, "recent").mockReturnValue(new Promise(() => {}));
  vi.spyOn(api, "progress").mockReturnValue(new Promise(() => {}));
});
describe("dashboard request states", () => {
  it("shows loading skeletons instead of invented financial values", () => {
    vi.spyOn(api, "summary").mockReturnValue(new Promise(() => {})); mount();
    expect(screen.getByRole("status", { name: "Loading financial summary" })).toBeInTheDocument();
    expect(screen.queryByText("RM 0.00")).not.toBeInTheDocument();
  });
  it("shows a useful error with a retry action", async () => {
    vi.spyOn(api, "summary").mockRejectedValue(new Error("Please try again.")); mount();
    expect(await screen.findByText("We couldn't load this just yet.")).toBeInTheDocument();
    expect(screen.getByRole("button", { name: "Try again" })).toBeInTheDocument();
  });
});
