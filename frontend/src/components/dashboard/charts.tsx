"use client";
import { useMoney } from "@/components/common/money-preferences";
import { Bar, BarChart, CartesianGrid, Cell, Pie, PieChart, ResponsiveContainer, Tooltip, XAxis, YAxis } from "recharts";
import type { CategorySpending, MonthlySummary, Decimal } from "@/lib/contracts";
import { compactMoney, percentage } from "@/lib/format";
import { EmptyState } from "@/components/common/states";

const months = ["Jan", "Feb", "Mar", "Apr", "May", "Jun", "Jul", "Aug", "Sep", "Oct", "Nov", "Dec"];
const colors = ["#228964", "#73bb9b", "#d5b877", "#91a9c2", "#b6a5bd", "#b5c886", "#d6a890", "#6e9390"];
export function IncomeExpenseChart({ data }: { data: MonthlySummary[] }) {
  const money = useMoney();
  if (data.every(item => Number(item.income) === 0 && Number(item.expenses) === 0)) {
    return <EmptyState compact title="Your year is ready to take shape" description="Add income and expenses to see your activity across the year." />;
  }
  return <div className="h-[250px] w-full min-w-0" role="img" aria-label="Monthly income and expenses chart">
    <ResponsiveContainer width="100%" height="100%" minWidth={0}><BarChart data={data.map(row => ({ ...row, income: Number(row.income), expenses: Number(row.expenses), raw: row, label: months[row.month - 1] }))} barCategoryGap="28%" margin={{ top: 10, right: 0, left: -18, bottom: 0 }}>
      <CartesianGrid vertical={false} stroke="var(--border)" strokeDasharray="3 4" />
      <XAxis dataKey="label" axisLine={false} tickLine={false} tick={{ fill: "var(--muted-foreground)", fontSize: 10 }} dy={6} />
      <YAxis axisLine={false} tickLine={false} tick={{ fill: "var(--muted-foreground)", fontSize: 10 }} tickFormatter={compactMoney} />
      <Tooltip cursor={{ fill: "var(--muted)", opacity: .7 }} content={({ active, payload, label }) => active && payload?.length
        ? <div className="rounded-xl border bg-card p-3 text-xs shadow-lg"><p className="mb-2 font-semibold">{label}</p>{payload.map(value => <div key={String(value.dataKey)} className="mt-1 flex justify-between gap-6"><span className="text-muted-foreground">{value.dataKey === "income" ? "Income" : "Expenses"}</span><span className="tabular font-semibold">{money(value.payload.raw[value.dataKey as "income" | "expenses"])}</span></div>)}</div> : null} />
      <Bar dataKey="income" fill="#278c65" radius={[3, 3, 0, 0]} maxBarSize={16} />
      <Bar dataKey="expenses" fill="#b7d7c6" radius={[3, 3, 0, 0]} maxBarSize={16} />
    </BarChart></ResponsiveContainer>
  </div>;
}
export function SpendingChart({ data, total }: { data: CategorySpending[]; total?: Decimal }) {
  const money = useMoney();
  if (!data.length) return <EmptyState compact title="A clean slate this month" description="Your expense categories will appear here as you add transactions." />;
  return <><div className="relative mx-auto h-[205px] max-w-xs" role="img" aria-label="Spending by category chart">
    <ResponsiveContainer width="100%" height="100%"><PieChart><Pie data={data.map(item => ({ ...item, plotAmount: Number(item.spentAmount) }))} dataKey="plotAmount" nameKey="categoryName" innerRadius={69} outerRadius={91} paddingAngle={3} cornerRadius={3} stroke="none">
      {data.map((item, index) => <Cell key={item.categoryId} fill={colors[index % colors.length]} />)}
    </Pie><Tooltip content={({ active, payload }) => active && payload?.length ? <div className="rounded-lg border bg-card px-3 py-2 text-xs shadow-md"><p className="font-medium">{payload[0].name}</p><p className="tabular mt-1">{money(payload[0].payload.spentAmount)}</p></div> : null} /></PieChart></ResponsiveContainer>
    <div className="pointer-events-none absolute inset-0 flex flex-col items-center justify-center"><span className="text-[10px] text-muted-foreground">Total spent</span><span className="tabular mt-1 text-xl font-semibold tracking-tight">{total === undefined ? "—" : money(total)}</span></div>
  </div><div className="mt-2 max-h-40 space-y-2.5 overflow-y-auto">{data.map((item, index) => <div key={item.categoryId} className="flex items-center gap-2 text-[11px]"><span className="size-2 shrink-0 rounded-full" style={{ background: colors[index % colors.length] }} /><span className="min-w-0 flex-1 truncate text-muted-foreground">{item.categoryName}</span><span className="tabular font-semibold">{percentage(item.percentage)}</span></div>)}</div></>;
}
