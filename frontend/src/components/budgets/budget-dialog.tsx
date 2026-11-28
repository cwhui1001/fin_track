"use client";
import { useForm } from "react-hook-form";
import { zodResolver } from "@hookform/resolvers/zod";
import { useMutation } from "@tanstack/react-query";
import { LoaderCircle } from "lucide-react";
import { toast } from "sonner";
import { api } from "@/lib/api";
import type { Budget } from "@/lib/contracts";
import { budgetFormSchema, type BudgetValues } from "@/lib/validation";
import { periodParts } from "@/lib/format";
import { useCategories, useFinance } from "@/hooks/use-finance";
import { Field, applyFormError } from "@/components/common/form-field";
import { FormError } from "@/components/common/states";
import { Dialog, DialogContent, DialogDescription, DialogFooter, DialogHeader, DialogTitle } from "@/components/ui/dialog";
import { Button } from "@/components/ui/button";
import { Input } from "@/components/ui/input";

export function BudgetDialog({ budget, period, onClose, onSaved }: {
  budget?: Budget; period: string; onClose: () => void; onSaved: (budget: Budget) => void;
}) {
  const categories = useCategories(); const { invalidate } = useFinance();
  const form = useForm<BudgetValues>({ resolver: zodResolver(budgetFormSchema), defaultValues: {
    categoryId: budget ? String(budget.category.id) : "", period: budget ? budget.year + "-" + String(budget.month).padStart(2, "0") : period,
    limitAmount: budget ? String(budget.limitAmount) : "",
  } });
  const mutation = useMutation({ mutationFn: (values: BudgetValues) => api.saveBudget({
    categoryId: Number(values.categoryId), ...periodParts(values.period), limitAmount: values.limitAmount,
  }, budget?.id), onSuccess: async saved => {
    await invalidate(); toast.success(budget ? "Budget updated" : "Budget created"); onSaved(saved); onClose();
  }, onError: error => applyFormError(error, form.setError, ["categoryId", "period", "limitAmount"]) });
  return <Dialog open onOpenChange={mutation.isPending ? undefined : open => { if (!open) onClose(); }}><DialogContent><DialogHeader>
    <DialogTitle>{budget ? "Edit budget" : "Create budget"}</DialogTitle><DialogDescription>Set a little intention for your monthly spending.</DialogDescription>
  </DialogHeader><form noValidate onSubmit={form.handleSubmit(values => mutation.mutate(values))} className="space-y-4">
    <Field id="budget-category" label="Expense category" error={form.formState.errors.categoryId?.message}><select id="budget-category" className="select h-11!" disabled={categories.isPending} {...form.register("categoryId")}><option value="">Select expense category</option>{categories.data?.filter(category => category.type === "EXPENSE").map(category => <option key={category.id} value={category.id}>{category.name}</option>)}</select></Field>
    {categories.isError && <FormError message={categories.error.message} />}
    <Field id="budget-month" label="Month" error={form.formState.errors.period?.message}><Input id="budget-month" type="month" min="1000-01" max="9999-12" {...form.register("period")} /></Field>
    <Field id="budget-limit" label="Monthly limit" error={form.formState.errors.limitAmount?.message}><div className="relative"><span className="absolute left-3 top-3 text-xs text-muted-foreground">RM</span><Input id="budget-limit" className="pl-11" inputMode="decimal" placeholder="0.00" {...form.register("limitAmount")} /></div></Field>
    <FormError message={form.formState.errors.root?.message} />
    <DialogFooter><Button type="button" variant="outline" disabled={mutation.isPending} onClick={onClose}>Cancel</Button><Button type="submit" disabled={mutation.isPending || categories.isPending || categories.isError}>{mutation.isPending && <LoaderCircle className="animate-spin" />}{budget ? "Save changes" : "Create budget"}</Button></DialogFooter>
  </form></DialogContent></Dialog>;
}
