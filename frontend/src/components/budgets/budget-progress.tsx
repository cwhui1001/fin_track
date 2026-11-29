import { useMoney } from "@/components/common/money-preferences";
import { AlertCircle, CheckCircle2, TriangleAlert } from "lucide-react";
import type { Budget } from "@/lib/contracts";
import { percentage } from "@/lib/format";
import { cn } from "@/lib/utils";

const statuses = {
  NORMAL: { label: "On track", text: "text-primary", bar: "bg-primary", background: "bg-primary/8", Icon: CheckCircle2 },
  WARNING: { label: "Approaching limit", text: "text-amber-700 dark:text-amber-300", bar: "bg-amber-500", background: "bg-amber-500/10", Icon: AlertCircle },
  EXCEEDED: { label: "Over budget", text: "text-destructive", bar: "bg-destructive", background: "bg-destructive/10", Icon: TriangleAlert },
};
export function BudgetProgress({ budget, compact = false }: { budget: Budget; compact?: boolean }) {
  const money = useMoney();
  const status = statuses[budget.status];
  const Icon = status.Icon;
  return <div className={compact ? "space-y-2.5" : "space-y-4"}>
    <div className="flex flex-wrap items-center justify-between gap-2"><span className={cn("inline-flex items-center gap-1.5 rounded-md px-2 py-1 text-[10px] font-medium", status.text, status.background)}><Icon className="size-3" />{status.label}</span>
      <span className="tabular text-xs font-semibold">{percentage(budget.utilizationPercentage)}</span></div>
    <div role="progressbar" aria-label={budget.category.name + " budget utilization"} aria-valuemin={0} aria-valuemax={100} aria-valuenow={Math.min(100, Math.max(0, Number(budget.utilizationPercentage)))}
      aria-valuetext={budget.utilizationPercentage + "% used, " + status.label} className="h-1.5 overflow-hidden rounded-full bg-muted">
      <div className={cn("h-full rounded-full transition-[width] duration-500", status.bar)} style={{ width: Math.min(100, Math.max(0, Number(budget.utilizationPercentage))) + "%" }} /></div>
    <div className="flex justify-between gap-3 text-[11px]"><span className="text-muted-foreground"><strong className="tabular font-medium text-foreground">{money(budget.spentAmount)}</strong> spent</span>
      <span className="text-muted-foreground">of <span className="tabular">{money(budget.limitAmount)}</span></span></div>
    {!compact && <div className="flex items-center justify-between border-t pt-4 text-xs"><span className="text-muted-foreground">Remaining</span><span className={cn("tabular font-semibold", budget.status === "EXCEEDED" ? "text-destructive" : "text-foreground")}>{money(budget.remainingAmount)}</span></div>}
  </div>;
}
