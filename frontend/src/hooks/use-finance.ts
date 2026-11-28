"use client";
import { useQuery, useQueryClient } from "@tanstack/react-query";
import { useAuth } from "@/components/auth/auth-provider";
import { api } from "@/lib/api";
import type { BudgetFilters, TransactionFilters } from "@/lib/contracts";

export function useFinance() {
  const { user } = useAuth();
  const client = useQueryClient();
  const prefix = [user?.id, "finance"] as const;
  return { prefix, invalidate: () => client.invalidateQueries({ queryKey: prefix }), enabled: !!user };
}
export function useCategories() {
  const { prefix, enabled } = useFinance();
  return useQuery({ queryKey: [...prefix, "categories"], queryFn: ({ signal }) => api.categories(signal), enabled });
}
export function useTransactions(filters: TransactionFilters) {
  const { prefix, enabled } = useFinance();
  return useQuery({ queryKey: [...prefix, "transactions", filters], queryFn: ({ signal }) => api.transactions(filters, signal), enabled });
}
export function useBudgets(filters: BudgetFilters) {
  const { prefix, enabled } = useFinance();
  return useQuery({ queryKey: [...prefix, "budgets", filters], queryFn: ({ signal }) => api.budgets(filters, signal), enabled });
}
