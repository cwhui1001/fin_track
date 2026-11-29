import type { Budget, Category, Transaction, User } from "@/lib/contracts";
export const user: User = { theme: "SYSTEM", defaultCurrency: "MYR", currencyDisplay: "SYMBOL", id: 7, name: "Test User", email: "test@example.test", createdAt: "2026-01-01T00:00:00Z", updatedAt: "2026-01-01T00:00:00Z" };
export const expense: Category = { id: 6, name: "Food & Drinks", type: "EXPENSE" };
export const income: Category = { id: 1, name: "Salary", type: "INCOME" };
export const transaction: Transaction = { id: 10, description: "Lunch", amount: "12.34", type: "EXPENSE", transactionDate: "2026-11-07", category: expense };
export const budget: Budget = { id: 3, category: expense, year: 2026, month: 11, limitAmount: "100.00", spentAmount: "80.00", remainingAmount: "20.00", utilizationPercentage: "80.00", status: "WARNING" };
