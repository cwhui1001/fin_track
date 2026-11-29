"use client";
import { z } from "zod";
import { parse as parseLossless } from "lossless-json";
import { budgetSchema, categorySchema, monthlySchema, pageSchema, spendingSchema, summarySchema,
  goalSchema, contributionSchema, comparisonSchema, type GoalInput, type ContributionInput, type PreferencesInput,
  transactionSchema, userSchema, type BudgetFilters, type BudgetInput, type CategoryInput,
  type TransactionFilters, type TransactionInput } from "@/lib/contracts";

export class ApiError extends Error {
  constructor(public status: number, message: string, public fields: Record<string, string> = {}) { super(message); this.name = "ApiError"; }
}
const unauthorizedListeners = new Set<() => void>();
export function onUnauthorized(listener: () => void) {
  unauthorizedListeners.add(listener);
  return () => { unauthorizedListeners.delete(listener); };
}
let csrf: { headerName: string; token: string } | null = null;
let csrfRequest: Promise<{ headerName: string; token: string }> | null = null;
export function resetCsrf() { csrf = null; csrfRequest = null; }

export async function getCsrf() {
  if (csrf) return csrf;
  if (!csrfRequest) {
    csrfRequest = request("/v1/auth/csrf", {
      schema: z.object({ headerName: z.literal("X-CSRF-TOKEN"), token: z.string().min(1) }), protected: false,
    }).then(value => { csrf = value; return value; }).finally(() => { csrfRequest = null; });
  }
  return csrfRequest;
}
interface Options<T> { method?: "GET" | "POST" | "PUT" | "DELETE"; body?: unknown; schema?: z.ZodType<T>; protected?: boolean; signal?: AbortSignal }
export async function request<T = undefined>(path: string, options: Options<T> = {}): Promise<T> {
  const method = options.method || "GET";
  const headers: Record<string, string> = { Accept: "application/json" };
  if (options.body !== undefined) headers["Content-Type"] = "application/json";
  if (method !== "GET") {
    const token = await getCsrf();
    headers[token.headerName] = token.token;
  }
  let response: Response;
  try {
    response = await fetch("/api" + path, {
      method, headers, credentials: "include", cache: "no-store", signal: options.signal,
      body: options.body === undefined ? undefined : JSON.stringify(options.body),
    });
  } catch (error) {
    if (error instanceof Error && error.name === "AbortError") throw error;
    throw new ApiError(0, "We couldn't connect. Please try again.");
  }
  const text = response.status === 204 ? "" : await response.text();
  let body: unknown;
  try {
    body = text ? parseLossless(text, null, raw => {
      const value = Number(raw);
      return !/[.eE]/.test(raw) && Number.isSafeInteger(value) ? value : raw;
    }) : undefined;
  } catch { body = undefined; }
  if (!response.ok) {
    const problem = z.object({ detail: z.string().optional(), errors: z.record(z.string(), z.string()).optional() }).safeParse(body);
    const detail = problem.success ? problem.data.detail : undefined;
    if (response.status === 401 && options.protected !== false) unauthorizedListeners.forEach(listener => listener());
    if (response.status === 403 && detail?.toLowerCase().includes("csrf")) {
      resetCsrf();
      throw new ApiError(403, "Your security token expired. Please try again.");
    }
    throw new ApiError(response.status, detail || "Something went wrong. Please try again.",
      problem.success ? problem.data.errors || {} : {});
  }
  if (!options.schema) return body as T;
  const parsed = options.schema.safeParse(body);
  if (!parsed.success) throw new ApiError(502, "We couldn't read the server response. Please refresh and try again.");
  return parsed.data;
}

export function queryString(filters: object = {}) {
  const search = new URLSearchParams();
  for (const [key, value] of Object.entries(filters)) {
    if (value !== undefined && value !== null && value !== "") search.set(key, String(value));
  }
  return search.size ? "?" + search.toString() : "";
}
const transactionPage = pageSchema(transactionSchema);
const budgetPage = pageSchema(budgetSchema);
export const api = {
  goals: (page: number, signal?: AbortSignal) => request("/savings-goals" + queryString({ page, size: 12 }), { schema: pageSchema(goalSchema), signal }),
  saveGoal: (body: GoalInput, id?: number) => request("/savings-goals" + (id ? "/" + id : ""), { method: id ? "PUT" : "POST", body, schema: goalSchema }),
  deleteGoal: (id: number) => request("/savings-goals/" + id, { method: "DELETE" }),
  allocate: (id: number, body: ContributionInput) => request("/savings-goals/" + id + "/contributions", { method: "POST", body, schema: goalSchema }),
  history: (id: number, page: number, signal?: AbortSignal) => request("/savings-goals/" + id + "/contributions" + queryString({ page, size: 10 }), { schema: pageSchema(contributionSchema), signal }),
  preferences: (body: PreferencesInput) => request("/v1/users/me/preferences", { method: "PUT", body, schema: userSchema }),
  changePassword: async (body: { currentPassword: string; newPassword: string }) => {
    try { await request("/v1/users/me/password", { method: "PUT", body, protected: false }); }
    catch (error) {
      if (error instanceof ApiError && error.status === 401) {
        if (await api.me() === null) unauthorizedListeners.forEach(listener => listener());
        else throw new ApiError(401, "Your current password is incorrect.");
      }
      throw error;
    }
    resetCsrf();
  },
  comparison: (year: number, month: number, signal?: AbortSignal) => request("/dashboard/comparison" + queryString({ year, month }), { schema: comparisonSchema, signal }),
  exportCsv: async (filters: TransactionFilters) => {
    let response: Response;
    try { response = await fetch("/api/transactions/export" + queryString(filters), { credentials: "include", cache: "no-store" }); }
    catch { throw new ApiError(0, "We couldn't connect. Please try again."); }
    if (!response.ok) {
      if (response.status === 401) unauthorizedListeners.forEach(listener => listener());
      let message = "Could not export transactions. Please try again.";
      try { const body = await response.json(); if (typeof body.detail === "string") message = body.detail; } catch {}
      throw new ApiError(response.status, message);
    }
    return response.blob();
  },
  me: async (signal?: AbortSignal) => {
    try { return await request("/v1/auth/me", { schema: userSchema, protected: false, signal }); }
    catch (error) { if (error instanceof ApiError && error.status === 401) return null; throw error; }
  },
  register: (body: { name: string; email: string; password: string }) =>
    request("/v1/auth/register", { method: "POST", body, schema: userSchema, protected: false }),
  login: async (body: { email: string; password: string }) => {
    const user = await request("/v1/auth/login", { method: "POST", body, schema: userSchema, protected: false });
    resetCsrf(); return user;
  },
  logout: async () => { await request("/v1/auth/logout", { method: "POST" }); resetCsrf(); },
  profile: async (body: { name: string; email: string; currentPassword: string }) => {
    try { return await request("/v1/users/me", { method: "PUT", body, schema: userSchema, protected: false }); }
    catch (error) {
      if (error instanceof ApiError && error.status === 401) {
        if (await api.me() === null) unauthorizedListeners.forEach(listener => listener());
        else throw new ApiError(401, "Your current password is incorrect.");
      }
      throw error;
    }
  },
  categories: (signal?: AbortSignal) => request("/categories", { schema: z.array(categorySchema), signal }),
  saveCategory: (body: CategoryInput, id?: number) => request("/categories" + (id ? "/" + id : ""),
    { method: id ? "PUT" : "POST", body, schema: categorySchema }),
  deleteCategory: (id: number) => request("/categories/" + id, { method: "DELETE" }),
  transactions: (filters: TransactionFilters, signal?: AbortSignal) =>
    request("/transactions" + queryString(filters), { schema: transactionPage, signal }),
  saveTransaction: (body: TransactionInput, id?: number) => request("/transactions" + (id ? "/" + id : ""),
    { method: id ? "PUT" : "POST", body, schema: transactionSchema }),
  deleteTransaction: (id: number) => request("/transactions/" + id, { method: "DELETE" }),
  budgets: (filters: BudgetFilters, signal?: AbortSignal) =>
    request("/budgets" + queryString(filters), { schema: budgetPage, signal }),
  saveBudget: (body: BudgetInput, id?: number) => request("/budgets" + (id ? "/" + id : ""),
    { method: id ? "PUT" : "POST", body, schema: budgetSchema }),
  deleteBudget: (id: number) => request("/budgets/" + id, { method: "DELETE" }),
  summary: (year: number, month: number, signal?: AbortSignal) =>
    request("/dashboard/summary" + queryString({ year, month }), { schema: summarySchema, signal }),
  monthly: (year: number, signal?: AbortSignal) =>
    request("/dashboard/monthly" + queryString({ year }), { schema: z.array(monthlySchema), signal }),
  spending: (year: number, month: number, signal?: AbortSignal) =>
    request("/dashboard/spending-by-category" + queryString({ year, month }), { schema: z.array(spendingSchema), signal }),
  recent: (filters: TransactionFilters, signal?: AbortSignal) =>
    request("/dashboard/recent-transactions" + queryString(filters), { schema: transactionPage, signal }),
  progress: (year: number, month: number, signal?: AbortSignal) =>
    request("/dashboard/budget-progress" + queryString({ year, month, size: 4 }), { schema: budgetPage, signal }),
};
