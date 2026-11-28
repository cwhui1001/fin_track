"use client";
import { useState } from "react";
import { useMutation } from "@tanstack/react-query";
import { CircleDollarSign, Pencil, Plus, Trash2 } from "lucide-react";
import { toast } from "sonner";
import { api } from "@/lib/api";
import type { Budget } from "@/lib/contracts";
import { currentPeriod, monthName, periodParts } from "@/lib/format";
import { useBudgets, useFinance } from "@/hooks/use-finance";
import { PageHeader } from "@/components/common/page-header";
import { MonthPicker } from "@/components/common/month-picker";
import { Pagination } from "@/components/common/pagination";
import { ConfirmDelete } from "@/components/common/confirm-delete";
import { EmptyState, ErrorState, Skeleton } from "@/components/common/states";
import { Button } from "@/components/ui/button";
import { Card } from "@/components/ui/card";
import { BudgetDialog } from "@/components/budgets/budget-dialog";
import { BudgetProgress } from "@/components/budgets/budget-progress";

export function BudgetsPage() {
  const [period, setPeriod] = useState(currentPeriod); const [page, setPage] = useState(0);
  const [dialog, setDialog] = useState<{ budget?: Budget } | null>(null);
  const [deleting, setDeleting] = useState<Budget | null>(null);
  const { invalidate } = useFinance();
  const budgets = useBudgets({ ...periodParts(period), page, size: 9 });
  const deletion = useMutation({ mutationFn: (id: number) => api.deleteBudget(id), onSuccess: async () => {
    setDeleting(null); setPage(0); await invalidate(); toast.success("Budget deleted");
  } });
  return <div className="page-enter"><PageHeader eyebrow="Spend with intention" title="Budgets" description={"A little structure for " + monthName(period) + "."}
    action={<div className="flex flex-wrap items-center gap-3"><MonthPicker value={period} onChange={value => { setPeriod(value); setPage(0); }} /><Button onClick={() => setDialog({})}><Plus />Create budget</Button></div>} />
    {budgets.isPending ? <div role="status" aria-label="Loading budgets" className="grid gap-5 md:grid-cols-2 xl:grid-cols-3">{[1,2,3].map(i => <Skeleton key={i} className="h-64 rounded-xl" />)}</div>
      : budgets.isError ? <ErrorState error={budgets.error} retry={() => { void budgets.refetch(); }} />
      : !budgets.data.content.length ? <EmptyState title="Give your month a plan" description="Create a budget for an expense category. We'll keep track of your actual spending." action={<Button onClick={() => setDialog({})}><Plus />Create budget</Button>} />
      : <><div className="grid gap-5 md:grid-cols-2 xl:grid-cols-3">{budgets.data.content.map(budget => <Card key={budget.id} className="p-5">
        <div className="mb-5 flex items-center gap-3"><span className="rounded-xl bg-primary/8 p-2.5 text-primary"><CircleDollarSign className="size-5" /></span><h2 className="min-w-0 flex-1 truncate text-sm font-semibold" title={budget.category.name}>{budget.category.name}</h2>
          <Button variant="ghost" size="icon" aria-label={"Edit " + budget.category.name + " budget"} onClick={() => setDialog({ budget })}><Pencil className="size-3.5!" /></Button>
          <Button variant="ghost" size="icon" className="hover:text-destructive" aria-label={"Delete " + budget.category.name + " budget"} onClick={() => { deletion.reset(); setDeleting(budget); }}><Trash2 className="size-3.5!" /></Button></div>
        <BudgetProgress budget={budget} />
      </Card>)}</div><div className="mt-5 overflow-hidden rounded-xl border bg-card"><Pagination page={page} size={9} total={budgets.data.totalElements} pages={budgets.data.totalPages} onChange={setPage} pending={budgets.isFetching} /></div></>}
    <p className="mt-6 text-[11px] text-muted-foreground">Progress reflects actual expenses in each category. Warnings begin at 80% of your limit.</p>
    {dialog && <BudgetDialog key={dialog.budget?.id || "new"} budget={dialog.budget} period={period} onClose={() => setDialog(null)} onSaved={budget => { setPeriod(budget.year + "-" + String(budget.month).padStart(2, "0")); setPage(0); }} />}
    <ConfirmDelete open={!!deleting} onOpenChange={open => { if (!open) setDeleting(null); }} title="Delete this budget?" description="This removes the monthly limit. Your transactions and spending history will stay as they are." pending={deletion.isPending} error={deletion.error} onConfirm={() => { if (deleting) deletion.mutate(deleting.id); }} />
  </div>;
}
