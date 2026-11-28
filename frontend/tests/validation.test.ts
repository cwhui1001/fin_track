import { describe, expect, it } from "vitest";
import { amountSchema, dateSchema, loginSchema, passwordSchema, registerSchema, transactionFormSchema } from "@/lib/validation";
import { money, safeRedirect } from "@/lib/format";

describe("financial and authentication validation", () => {
  it.each(["0", "-1", "1.001", "1e4", "100000000000000000", "NaN"])("rejects invalid amount %s", amount => {
    expect(amountSchema.safeParse(amount).success).toBe(false);
  });
  it.each(["0.01", "123.45", "99999999999999999.99"])("keeps valid amount %s as a string", amount => {
    expect(amountSchema.parse(amount)).toBe(amount);
  });
  it("uses calendar validation including leap years", () => {
    expect(dateSchema.safeParse("2024-02-29").success).toBe(true);
    expect(dateSchema.safeParse("2026-02-29").success).toBe(false);
    expect(dateSchema.safeParse("2026-11-31").success).toBe(false);
    expect(dateSchema.safeParse("0999-01-01").success).toBe(false);
  });
  it("validates registration strength, matching confirmation, and UTF-8 bytes", () => {
    expect(passwordSchema.safeParse("ValidPass123!").success).toBe(true);
    expect(passwordSchema.safeParse("alllowercase123!").success).toBe(false);
    expect(passwordSchema.safeParse("Aa!9" + "é".repeat(35)).success).toBe(false);
    expect(registerSchema.safeParse({ name: "Test", email: "test@example.test", password: "ValidPass123!", confirmPassword: "different" }).success).toBe(false);
  });
  it("requires category and valid email without trimming passwords", () => {
    expect(transactionFormSchema.safeParse({ description: "Lunch", amount: "1", type: "EXPENSE", transactionDate: "2026-11-07", categoryId: "" }).success).toBe(false);
    expect(loginSchema.safeParse({ email: "bad", password: "password" }).success).toBe(false);
    expect(loginSchema.parse({ email: " test@example.test ", password: " ValidPass123! " }).password).toBe(" ValidPass123! ");
  });
  it("formats MYR without losing large decimal cents", () => {
    expect(money("99999999999999999.99")).toContain("99,999,999,999,999,999.99");
    expect(money("-12.34")).toContain("12.34");
  });
  it("only redirects to known internal workspace routes", () => {
    expect(safeRedirect("/transactions")).toBe("/transactions");
    expect(safeRedirect("https://evil.example")).toBe("/dashboard");
    expect(safeRedirect("//evil.example")).toBe("/dashboard");
  });
});
