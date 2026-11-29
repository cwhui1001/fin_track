import { z } from "zod";

const id = z.number().int().positive().safe();
// Decimal strings preserve BigDecimal cents when the JSON number exceeds JS precision.
const money = z.union([z.number().finite(), z.string().regex(/^-?\d+(\.\d+)?([eE][+-]?\d+)?$/)]);
export type Decimal = z.infer<typeof money>;
export const transactionTypeSchema = z.enum(["INCOME", "EXPENSE"]);
export const categorySchema = z.object({ id, name: z.string(), type: transactionTypeSchema });
export const transactionSchema = z.object({
  id, description: z.string(), amount: money, type: transactionTypeSchema,
  transactionDate: z.string(), category: categorySchema,
});
export const userSchema = z.object({
  id, name: z.string(), email: z.string().email(), createdAt: z.string(), updatedAt: z.string(),
  theme: z.enum(["LIGHT","DARK","SYSTEM"]).default("SYSTEM"), defaultCurrency: z.literal("MYR").default("MYR"), currencyDisplay: z.enum(["SYMBOL","CODE"]).default("SYMBOL"),
});
export const budgetSchema = z.object({
  id, category: categorySchema, year: z.number().int(), month: z.number().int(),
  limitAmount: money, spentAmount: money, remainingAmount: money, utilizationPercentage: money,
  status: z.enum(["NORMAL", "WARNING", "EXCEEDED"]),
});
export const summarySchema = z.object({
  totalIncome: money, totalExpenses: money, netBalance: money, year: z.number().int(), month: z.number().int(),
  monthlyIncome: money, monthlyExpenses: money, monthlySavings: money, savingsRate: money.nullable(),
});
export const monthlySchema = z.object({
  year: z.number().int(), month: z.number().int(), income: money, expenses: money,
  savings: money, savingsRate: money.nullable(),
});
export const spendingSchema = z.object({
  categoryId: id, categoryName: z.string(), spentAmount: money, percentage: money,
});
export function pageSchema<T extends z.ZodType>(item: T) {
  return z.object({ content: z.array(item), page: z.number().int(), size: z.number().int(),
    totalElements: z.number().int().nonnegative(), totalPages: z.number().int().nonnegative() });
}
export type TransactionType = z.infer<typeof transactionTypeSchema>;
export type Category = z.infer<typeof categorySchema>;
export type Transaction = z.infer<typeof transactionSchema>;
export type User = z.infer<typeof userSchema>;
export type Budget = z.infer<typeof budgetSchema>;
export type Summary = z.infer<typeof summarySchema>;
export type MonthlySummary = z.infer<typeof monthlySchema>;
export type CategorySpending = z.infer<typeof spendingSchema>;
export interface Page<T> { content: T[]; page: number; size: number; totalElements: number; totalPages: number }
export interface TransactionInput { description: string; amount: string; type: TransactionType; transactionDate: string; categoryId: number }
export interface BudgetInput { categoryId: number; year: number; month: number; limitAmount: string }
export interface CategoryInput { name: string; type: TransactionType }
export interface TransactionFilters {
  page?: number; size?: number; search?: string; categoryId?: string; type?: string;
  fromDate?: string; toDate?: string; sortBy?: string; direction?: "ASC" | "DESC";
}
export interface BudgetFilters { page?: number; size?: number; year?: number; month?: number; categoryId?: string }

export const goalSchema = z.object({
  id, name: z.string(), targetAmount: money, savedAmount: money, targetDate: z.string(), description: z.string(),
  remainingAmount: money, progressPercentage: money, status: z.enum(["ACTIVE","COMPLETED"]),
});
export const contributionSchema = z.object({
  id, kind: z.enum(["CONTRIBUTION","WITHDRAWAL"]), amount: money, balanceAfter: money, note: z.string(), createdAt: z.string(),
});
export const comparisonSchema = z.object({
  year: z.number().int(), month: z.number().int(), previousYear: z.number().int(), previousMonth: z.number().int(),
  income: money, expenses: money, savings: money, previousIncome: money, previousExpenses: money, previousSavings: money,
  incomeChange: money, expensesChange: money, savingsChange: money,
});
export type Goal = z.infer<typeof goalSchema>;
export type Contribution = z.infer<typeof contributionSchema>;
export interface GoalInput { name: string; targetAmount: string; targetDate: string; description: string }
export interface ContributionInput { kind: "CONTRIBUTION" | "WITHDRAWAL"; amount: string; note: string }
export interface PreferencesInput { theme: "LIGHT" | "DARK" | "SYSTEM"; defaultCurrency: "MYR"; currencyDisplay: "SYMBOL" | "CODE" }
