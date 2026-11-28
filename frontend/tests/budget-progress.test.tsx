import { render, screen } from "@testing-library/react";
import { describe, expect, it } from "vitest";
import { BudgetProgress } from "@/components/budgets/budget-progress";
import { budget } from "./fixtures";

describe("authoritative budget progress", () => {
  it("shows the backend warning at 80 percent", () => {
    render(<BudgetProgress budget={budget} />);
    expect(screen.getByText("Approaching limit")).toBeInTheDocument();
    expect(screen.getByRole("progressbar")).toHaveAttribute("aria-valuenow", "80");
    expect(screen.getByText(/20\.00/)).toBeInTheDocument();
  });
  it("caps only the visual bar and preserves exceeded values", () => {
    render(<BudgetProgress budget={{ ...budget, status: "EXCEEDED", spentAmount: "125", remainingAmount: "-25", utilizationPercentage: "125" }} />);
    expect(screen.getByText("Over budget")).toBeInTheDocument(); expect(screen.getByText("125%")).toBeInTheDocument();
    expect(screen.getByRole("progressbar")).toHaveAttribute("aria-valuenow", "100");
  });
  it("does not infer a warning from rounded display percentages", () => {
    render(<BudgetProgress budget={{ ...budget, status: "NORMAL", utilizationPercentage: "80" }} />);
    expect(screen.getByText("On track")).toBeInTheDocument(); expect(screen.queryByText("Approaching limit")).not.toBeInTheDocument();
  });
});
