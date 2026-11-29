"use client";
import { useMoney } from "@/components/common/money-preferences";
import Link from "next/link";
import { useState } from "react";
import { useQuery } from "@tanstack/react-query";
import { ArrowDownLeft, ArrowRight, ArrowUpRight, CircleDollarSign, Plus, Sprout, WalletCards } from "lucide-react";
import { api } from "@/lib/api";
import { currentPeriod, monthName, percentage, periodParts } from "@/lib/format";
import { useAuth } from "@/components/auth/auth-provider";
import { useFinance } from "@/hooks/use-finance";
import { PageHeader } from "@/components/common/page-header";
import { MonthPicker } from "@/components/common/month-picker";
import { EmptyState, ErrorState, Skeleton } from "@/components/common/states";
import { Button } from "@/components/ui/button";
import { Card, CardContent, CardHeader, CardTitle } from "@/components/ui/card";
import { TransactionDialog } from "@/components/transactions/transaction-dialog";
import { TransactionTable } from "@/components/transactions/transaction-table";
import { BudgetProgress } from "@/components/budgets/budget-progress";
import { IncomeExpenseChart, SpendingChart } from "@/components/dashboard/charts";

export function DashboardPage() {
  const money = useMoney();
  const [period, setPeriod] = useState(currentPeriod); const [adding, setAdding] = useState(false);
  const { year, month } = periodParts(period); const { user } = useAuth(); const { prefix, enabled } = useFinance();
  const summary = useQuery({ queryKey: [...prefix, "summary", period], queryFn: ({ signal }) => api.summary(year, month, signal), enabled });
  const monthly = useQuery({ queryKey: [...prefix, "monthly", year], queryFn: ({ signal }) => api.monthly(year, signal), enabled });
  const spending = useQuery({ queryKey: [...prefix, "spending", period], queryFn: ({ signal }) => api.spending(year, month, signal), enabled });
  const recent = useQuery({ queryKey: [...prefix, "recent", period], queryFn: ({ signal }) => api.recent({
    size: 5, fromDate: period + "-01", toDate: period + "-" + String(new Date(year, month, 0).getDate()).padStart(2, "0"),
  }, signal), enabled });
  const budgets = useQuery({ queryKey: [...prefix, "progress", period], queryFn: ({ signal }) => api.progress(year, month, signal), enabled });
  const retry = (refetch: () => Promise<unknown>) => () => { void refetch(); };
  return <div className="page-enter"><PageHeader eyebrow={"Welcome back, " + (user?.name.split(" ")[0] || "")} title="Your money, at a glance." description="A little clarity for a more intentional month."
    action={<div className="flex flex-wrap items-center gap-3"><MonthPicker value={period} onChange={setPeriod} /><Button onClick={() => setAdding(true)}><Plus />Add transaction</Button></div>} />
    {summary.isPending ? <div role="status" aria-label="Loading financial summary" className="mb-6 grid gap-4 sm:grid-cols-2 xl:grid-cols-4">{[1,2,3,4].map(i => <Skeleton key={i} className="h-[156px] rounded-xl" />)}</div>
      : summary.isError ? <div className="mb-6"><ErrorState error={summary.error} retry={retry(summary.refetch)} /></div>
      : <div className="mb-6 grid gap-4 sm:grid-cols-2 xl:grid-cols-4">
        <Card className="relative overflow-hidden border-[#154b36] bg-[#154b36] p-5 text-white">
          <div className="pointer-events-none absolute -bottom-14 -right-12 size-40 rounded-full border-[18px] border-white/[.035]" /><div className="pointer-events-none absolute -bottom-7 -right-4 size-24 rounded-full border-[14px] border-white/[.035]" />
          <div className="flex items-center justify-between"><p className="text-[11px] font-medium text-emerald-50/75">Total balance</p><WalletCards className="size-4 text-emerald-100/60" /></div>
          <p className="tabular relative mt-5 truncate text-[27px] font-semibold" title={money(summary.data.netBalance)}>{money(summary.data.netBalance)}</p>
          <p className="relative mt-3 text-[10px] text-emerald-50/55">Your income less expenses, all time</p>
        </Card>
        {[{ title: "Monthly income", value: summary.data.monthlyIncome, Icon: ArrowDownLeft, className: "bg-emerald-500/10 text-primary", note: "Money coming in" },
          { title: "Monthly expenses", value: summary.data.monthlyExpenses, Icon: ArrowUpRight, className: "bg-orange-500/10 text-orange-600 dark:text-orange-300", note: "Money going out" },
          { title: "Monthly savings", value: summary.data.monthlySavings, Icon: Sprout, className: "bg-sky-500/10 text-sky-600 dark:text-sky-300", note: summary.data.savingsRate === null ? "Savings rate unavailable without income" : percentage(summary.data.savingsRate) + " savings rate" },
        ].map(({ title, value, Icon, className, note }) => <Card key={title} className="p-5"><div className="flex items-center justify-between"><p className="text-[11px] text-muted-foreground">{title}</p><span className={"rounded-lg p-1.5 " + className}><Icon className="size-3.5" /></span></div>
          <p className="tabular mt-3.5 truncate text-[27px] font-semibold" title={money(value)}>{money(value)}</p><p className="mt-3 text-[10px] text-muted-foreground">{note}</p></Card>)}
      </div>}
    <div className="mb-6 grid gap-6 xl:grid-cols-[1.6fr_1fr]">
      <Card className="min-w-0"><CardHeader><div><CardTitle>Income & expenses</CardTitle><p className="mt-1 text-[11px] text-muted-foreground">The bigger picture for {year}</p></div><div className="flex gap-3 pt-1 text-[9px] text-muted-foreground"><span className="flex items-center gap-1.5"><i className="size-1.5 rounded-full bg-[#278c65]" />Income</span><span className="flex items-center gap-1.5"><i className="size-1.5 rounded-full bg-[#b7d7c6]" />Expenses</span></div></CardHeader>
        <CardContent className="px-4 pt-6">{monthly.isPending ? <Skeleton className="h-[250px]" /> : monthly.isError ? <ErrorState error={monthly.error} retry={retry(monthly.refetch)} /> : <IncomeExpenseChart data={monthly.data} />}</CardContent>
      </Card>
      <Card className="min-w-0"><CardHeader><div><CardTitle>Where it went</CardTitle><p className="mt-1 text-[11px] text-muted-foreground">Spending by category · {monthName(period)}</p></div><CircleDollarSign className="size-4 text-muted-foreground" /></CardHeader>
        <CardContent className="pt-0">{spending.isPending ? <Skeleton className="mx-auto my-7 size-44 rounded-full" /> : spending.isError ? <ErrorState error={spending.error} retry={retry(spending.refetch)} /> : <SpendingChart data={spending.data} total={summary.data?.monthlyExpenses} />}</CardContent>
      </Card>
    </div>
    <div className="grid gap-6 xl:grid-cols-[1.6fr_1fr]">
      <Card className="min-w-0 overflow-hidden"><CardHeader className="mb-5 items-center"><div><CardTitle>Recent transactions</CardTitle><p className="mt-1 text-[11px] text-muted-foreground">Your latest activity this month</p></div><Link href="/transactions" className="flex items-center gap-1 text-[11px] font-medium text-primary hover:underline">View all<ArrowRight className="size-3" /></Link></CardHeader>
        {recent.isPending ? <div className="space-y-4 p-5">{[1,2,3].map(i => <Skeleton key={i} className="h-12" />)}</div> : recent.isError ? <ErrorState error={recent.error} retry={retry(recent.refetch)} />
          : !recent.data.content.length ? <EmptyState compact title="Nothing recorded this month" description="Your next transaction is a good place to start." action={<Button variant="outline" size="sm" onClick={() => setAdding(true)}><Plus />Add transaction</Button>} />
          : <TransactionTable transactions={recent.data.content} compact />}
      </Card>
      <Card className="min-w-0"><CardHeader className="items-center"><div><CardTitle>Budget overview</CardTitle><p className="mt-1 text-[11px] text-muted-foreground">A check-in on your monthly limits</p></div><Link href="/budgets" className="flex items-center gap-1 text-[11px] font-medium text-primary hover:underline">View all<ArrowRight className="size-3" /></Link></CardHeader>
        <CardContent>{budgets.isPending ? <div className="space-y-4">{[1,2].map(i => <Skeleton key={i} className="h-20" />)}</div> : budgets.isError ? <ErrorState error={budgets.error} retry={retry(budgets.refetch)} />
          : !budgets.data.content.length ? <EmptyState compact title="Give this month a little direction" description="Set a category budget and we'll track the progress." action={<Button asChild variant="outline" size="sm"><Link href="/budgets"><Plus />Create a budget</Link></Button>} />
          : <div className="space-y-5">{budgets.data.content.map(budget => <div key={budget.id} className="border-b pb-5 last:border-0 last:pb-0"><h3 className="mb-3 text-xs font-semibold">{budget.category.name}</h3><BudgetProgress budget={budget} compact /></div>)}</div>}</CardContent>
      </Card>
    </div>
    {adding && <TransactionDialog open onOpenChange={setAdding} />}
  </div>;
}
