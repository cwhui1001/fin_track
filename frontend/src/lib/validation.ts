import { z } from "zod";
const byteLimit = (value: string) => new TextEncoder().encode(value).length <= 72;
export const passwordSchema = z.string().min(12, "Use at least 12 characters.")
  .refine(value => Array.from(value).length >= 12, "Use at least 12 characters.")
  .refine(value => /\p{Lu}/u.test(value), "Add an uppercase letter.")
  .refine(value => /\p{Ll}/u.test(value), "Add a lowercase letter.")
  .refine(value => /\p{Nd}/u.test(value), "Add a number.")
  .refine(value => /[^\p{L}\p{N}\s]/u.test(value), "Add a symbol.")
  .refine(byteLimit, "Use at most 72 UTF-8 bytes.");
const email = z.string().trim().min(1, "Enter your email.").email("Enter a valid email.").max(254);
const name = z.string().trim().min(1, "Enter your name.").max(100, "Use at most 100 characters.");
const credential = z.string().min(1, "Enter your password.").refine(byteLimit, "Use at most 72 UTF-8 bytes.");
export const loginSchema = z.object({ email, password: credential });
export const registerSchema = z.object({ name, email, password: passwordSchema, confirmPassword: z.string() })
  .refine(data => data.password === data.confirmPassword, { path: ["confirmPassword"], message: "Passwords don't match." });
export const profileSchema = z.object({ name, email, currentPassword: credential });
export const amountSchema = z.string().trim().regex(/^\d{1,17}(\.\d{1,2})?$/, "Enter an amount with up to 2 decimal places.")
  .refine(value => !/^0+(\.0+)?$/.test(value), "Amount must be greater than zero.");
export const periodSchema = z.string().regex(/^[1-9]\d{3}-(0[1-9]|1[0-2])$/, "Select a valid month.");
export const dateSchema = z.string().regex(/^[1-9]\d{3}-\d{2}-\d{2}$/, "Select a valid date.")
  .refine(value => {
    const date = new Date(value + "T12:00:00Z");
    return !Number.isNaN(date.getTime()) && date.toISOString().slice(0, 10) === value;
  }, "Select a valid date.");
export const categoryFormSchema = z.object({ name: z.string().trim().min(1, "Enter a category name.").max(100), type: z.enum(["INCOME", "EXPENSE"]) });
export const transactionFormSchema = z.object({
  description: z.string().trim().min(1, "Enter a description.").max(255), amount: amountSchema,
  type: z.enum(["INCOME", "EXPENSE"]), transactionDate: dateSchema, categoryId: z.string().min(1, "Select a category."),
});
export const budgetFormSchema = z.object({ categoryId: z.string().min(1, "Select an expense category."), period: periodSchema, limitAmount: amountSchema });
export type LoginValues = z.infer<typeof loginSchema>;
export type RegisterValues = z.infer<typeof registerSchema>;
export type TransactionValues = z.infer<typeof transactionFormSchema>;
export type CategoryValues = z.infer<typeof categoryFormSchema>;
export type BudgetValues = z.infer<typeof budgetFormSchema>;
export type ProfileValues = z.infer<typeof profileSchema>;

export const goalFormSchema = z.object({ name: z.string().trim().min(1, "Enter a goal name.").max(100), targetAmount: amountSchema, targetDate: dateSchema, description: z.string().trim().max(1000) });
export const contributionFormSchema = z.object({ kind: z.enum(["CONTRIBUTION","WITHDRAWAL"]), amount: amountSchema, note: z.string().trim().max(255) });
export const passwordChangeSchema = z.object({ currentPassword: credential, newPassword: passwordSchema, confirmPassword: z.string() })
  .refine(value => value.newPassword === value.confirmPassword, { path: ["confirmPassword"], message: "Passwords don't match." })
  .refine(value => value.newPassword !== value.currentPassword, { path: ["newPassword"], message: "Choose a different password." });
export type GoalValues = z.infer<typeof goalFormSchema>;
export type ContributionValues = z.infer<typeof contributionFormSchema>;
export type PasswordChangeValues = z.infer<typeof passwordChangeSchema>;
