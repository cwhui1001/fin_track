"use client";
import { useMoney } from "@/components/common/money-preferences";
import { ArrowDownLeft, ArrowUpRight, BriefcaseBusiness, Pencil, Tag, Trash2 } from "lucide-react";
import type { Transaction, TransactionType } from "@/lib/contracts";
import { dateLabel } from "@/lib/format";
import { cn } from "@/lib/utils";
import { Button } from "@/components/ui/button";

export function TypeBadge({ type }: { type: TransactionType }) {
  return <span className={cn("inline-flex items-center gap-1 rounded-md px-2 py-1 text-[10px] font-medium", type === "INCOME" ? "bg-emerald-500/10 text-emerald-700 dark:text-emerald-400" : "bg-orange-500/10 text-orange-700 dark:text-orange-300")}>{type === "INCOME" ? <ArrowDownLeft className="size-3" /> : <ArrowUpRight className="size-3" />}{type === "INCOME" ? "Income" : "Expense"}</span>;
}
export function TransactionTable({ transactions, onEdit, onDelete, compact = false }: {
  transactions: Transaction[]; onEdit?: (transaction: Transaction) => void; onDelete?: (transaction: Transaction) => void; compact?: boolean;
}) {
  const money = useMoney();
  return <div className="overflow-x-auto"><table className="w-full min-w-[580px] text-left text-xs">
    <thead><tr className="border-b bg-background/60 text-[10px] font-medium text-muted-foreground">
      <th className="px-5 py-3 font-medium">Transaction</th><th className="px-4 py-3 font-medium">Category</th>
      {!compact && <th className="px-4 py-3 font-medium">Type</th>}<th className="px-4 py-3 font-medium">Date</th>
      <th className="px-5 py-3 text-right font-medium">Amount</th>{onEdit && <th className="w-20 pr-4"><span className="sr-only">Actions</span></th>}
    </tr></thead>
    <tbody>{transactions.map(transaction => <tr key={transaction.id} className="border-b last:border-0 hover:bg-muted/30">
      <td className="px-5 py-4"><div className="flex items-center gap-3"><span className={cn("flex size-9 shrink-0 items-center justify-center rounded-xl", transaction.type === "INCOME" ? "bg-emerald-500/10 text-emerald-700 dark:text-emerald-400" : "bg-muted text-muted-foreground")}>{transaction.type === "INCOME" ? <BriefcaseBusiness className="size-4" /> : <Tag className="size-4" />}</span>
        <span className="max-w-56 truncate font-medium" title={transaction.description}>{transaction.description}</span></div></td>
      <td className="px-4 py-4"><span className="rounded-md border border-border/80 bg-background/70 px-2 py-1 text-[10px] text-muted-foreground">{transaction.category.name}</span></td>
      {!compact && <td className="px-4 py-4"><TypeBadge type={transaction.type} /></td>}
      <td className="whitespace-nowrap px-4 py-4 text-[11px] text-muted-foreground">{dateLabel(transaction.transactionDate)}</td>
      <td className={cn("tabular whitespace-nowrap px-5 py-4 text-right text-[13px] font-semibold", transaction.type === "INCOME" && "text-primary")}>{transaction.type === "INCOME" ? "+" : "−"}{money(transaction.amount)}</td>
      {onEdit && <td className="pr-4"><div className="flex justify-end gap-0.5"><Button variant="ghost" size="icon" aria-label={"Edit " + transaction.description} onClick={() => onEdit(transaction)}><Pencil className="size-3.5!" /></Button><Button variant="ghost" size="icon" aria-label={"Delete " + transaction.description} className="hover:text-destructive" onClick={() => onDelete?.(transaction)}><Trash2 className="size-3.5!" /></Button></div></td>}
    </tr>)}</tbody>
  </table></div>;
}
