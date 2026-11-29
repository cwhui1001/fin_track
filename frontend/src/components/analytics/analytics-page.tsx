"use client";
import { useState } from "react";
import { useQuery } from "@tanstack/react-query";
import { LineChart, Line, XAxis, YAxis, CartesianGrid, Tooltip, ResponsiveContainer } from "recharts";
import { api } from "@/lib/api";
import { currentPeriod, periodParts, compactMoney, monthName, percentage } from "@/lib/format";
import { useFinance, useBudgets } from "@/hooks/use-finance";
import { useMoney } from "@/components/common/money-preferences";
import { PageHeader } from "@/components/common/page-header";
import { MonthPicker } from "@/components/common/month-picker";
import { Pagination } from "@/components/common/pagination";
import { EmptyState, ErrorState, Skeleton } from "@/components/common/states";
import { IncomeExpenseChart } from "@/components/dashboard/charts";
import { BudgetProgress } from "@/components/budgets/budget-progress";
import { Card } from "@/components/ui/card";
export function AnalyticsPage() {
 const [period,setPeriod] = useState(currentPeriod); const [page,setPage] = useState(0);
 const {year,month} = periodParts(period); const {prefix,enabled} = useFinance(); const money = useMoney();
 const monthly = useQuery({queryKey:[...prefix,"monthly",year],queryFn:({signal})=>api.monthly(year,signal),enabled});
 const spending = useQuery({queryKey:[...prefix,"spending",period],queryFn:({signal})=>api.spending(year,month,signal),enabled});
 const comparison = useQuery({queryKey:[...prefix,"comparison",period],queryFn:({signal})=>api.comparison(year,month,signal),enabled});
 const budgets = useBudgets({year,month,page,size:6});
 return <div className="page-enter"><PageHeader eyebrow="Find your patterns" title="Analytics" description="Real spending, clearer decisions. All values are calculated by FinTrack." action={<MonthPicker value={period} onChange={value=>{setPeriod(value);setPage(0);}} />} />
 {comparison.isPending ? <Skeleton className="mb-6 h-32" /> : comparison.isError ? <ErrorState error={comparison.error} retry={()=>{void comparison.refetch();}} /> : <div className="mb-6 grid gap-4 md:grid-cols-3">{[
  {label:"Income",value:comparison.data.income,old:comparison.data.previousIncome,change:comparison.data.incomeChange},
  {label:"Expenses",value:comparison.data.expenses,old:comparison.data.previousExpenses,change:comparison.data.expensesChange},
  {label:"Savings",value:comparison.data.savings,old:comparison.data.previousSavings,change:comparison.data.savingsChange},
 ].map(item=><Card key={item.label} className="min-w-0 p-5"><h2 className="text-xs text-muted-foreground">{item.label}</h2><p className="mt-3 break-words text-xl font-semibold">{money(item.value)}</p><p className="mt-2 text-xs text-muted-foreground">Previous month: {money(item.old)}</p><p className="mt-2 break-words text-xs">Change: {money(item.change)}</p></Card>)}</div>}
 <div className="grid items-start gap-6 xl:grid-cols-2"><Card className="min-w-0 p-5"><h2 className="mb-5 font-semibold">Income & expenses · {year}</h2>{monthly.isPending?<Skeleton className="h-64" />:monthly.isError?<ErrorState error={monthly.error} retry={()=>{void monthly.refetch();}} />:<IncomeExpenseChart data={monthly.data} />}</Card>
 <Card className="min-w-0 p-5"><h2 className="mb-5 font-semibold">Monthly savings trend · {year}</h2>{monthly.isPending?<Skeleton className="h-64" />:monthly.isError?<ErrorState error={monthly.error} retry={()=>{void monthly.refetch();}} />:<div role="img" aria-label="Monthly savings trend chart" className="h-[250px]"><ResponsiveContainer width="100%" height="100%" minWidth={0}><LineChart data={monthly.data.map(row=>({...row,plotSavings:Number(row.savings),raw:row.savings,label:new Intl.DateTimeFormat("en-MY",{month:"short"}).format(new Date(year,row.month-1,1))}))}><CartesianGrid stroke="var(--border)" strokeDasharray="3 4" /><XAxis dataKey="label" tick={{fontSize:10,fill:"var(--muted-foreground)"}} /><YAxis tickFormatter={compactMoney} tick={{fontSize:10,fill:"var(--muted-foreground)"}} /><Tooltip content={({active,payload})=>active&&payload?.length?<div className="rounded-xl border bg-card p-3 text-xs">{money(payload[0].payload.raw)}</div>:null} /><Line dataKey="plotSavings" stroke="#228964" strokeWidth={2} dot={false} /></LineChart></ResponsiveContainer></div>}</Card>
 <Card className="min-w-0 p-5"><h2 className="mb-5 font-semibold">Highest spending categories · {monthName(period)}</h2>{spending.isPending?<Skeleton className="h-40" />:spending.isError?<ErrorState error={spending.error} retry={()=>{void spending.refetch();}} />:!spending.data.length?<EmptyState compact title="No spending this month" description="Add an expense to see your category ranking." />:<ol className="space-y-4">{spending.data.slice(0,5).map((row,index)=><li key={row.categoryId} className="flex min-w-0 gap-3 text-xs"><span className="font-semibold text-primary">{index+1}.</span><span className="min-w-0 flex-1 break-words">{row.categoryName}</span><span className="text-right">{money(row.spentAmount)}<span className="mt-1 block text-muted-foreground">{percentage(row.percentage)}</span></span></li>)}</ol>}</Card>
 <Card className="min-w-0 p-5"><h2 className="mb-5 font-semibold">Budget utilization</h2>{budgets.isPending?<Skeleton className="h-40" />:budgets.isError?<ErrorState error={budgets.error} retry={()=>{void budgets.refetch();}} />:!budgets.data.content.length?<EmptyState compact title="No budgets this month" description="Create monthly budgets to compare spending with your limits." />:<div className="space-y-5">{budgets.data.content.map(budget=><div key={budget.id}><h3 className="mb-2 text-xs font-medium">{budget.category.name}</h3><BudgetProgress budget={budget} compact /></div>)}</div>}
 {budgets.data&&<Pagination page={page} size={6} total={budgets.data.totalElements} pages={budgets.data.totalPages} onChange={setPage} pending={budgets.isFetching} />}</Card>
 </div></div>;
}
