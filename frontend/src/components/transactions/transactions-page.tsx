"use client";
import { useEffect, useState } from "react";
import { useMutation } from "@tanstack/react-query";
import { Download, Plus, Search, SlidersHorizontal, X } from "lucide-react";
import { toast } from "sonner";
import { api } from "@/lib/api";
import type { Transaction } from "@/lib/contracts";
import { useCategories, useFinance, useTransactions } from "@/hooks/use-finance";
import { PageHeader } from "@/components/common/page-header";
import { ConfirmDelete } from "@/components/common/confirm-delete";
import { Pagination } from "@/components/common/pagination";
import { EmptyState, ErrorState, FormError, Skeleton } from "@/components/common/states";
import { Input } from "@/components/ui/input";
import { Button } from "@/components/ui/button";
import { Card } from "@/components/ui/card";
import { TransactionDialog } from "@/components/transactions/transaction-dialog";
import { TransactionTable } from "@/components/transactions/transaction-table";

export function TransactionsPage() {
  const categories = useCategories(); const { invalidate } = useFinance();
  const [exporting, setExporting] = useState(false);
  const [page, setPage] = useState(0); const [size, setSize] = useState(10);
  const [search, setSearch] = useState(""); const [debounced, setDebounced] = useState("");
  const [categoryId, setCategoryId] = useState(""); const [type, setType] = useState("");
  const [fromDate, setFromDate] = useState(""); const [toDate, setToDate] = useState("");
  const [sort, setSort] = useState("date:DESC"); const [dialog, setDialog] = useState<{ transaction?: Transaction } | null>(null);
  const [deleting, setDeleting] = useState<Transaction | null>(null);
  useEffect(() => { const timer = setTimeout(() => setDebounced(search.trim()), 300); return () => clearTimeout(timer); }, [search]);
  const invalidDates = !!fromDate && !!toDate && fromDate > toDate;
  const [sortBy, direction] = sort.split(":");
  const transactions = useTransactions({ page, size, search: debounced, categoryId, type,
    fromDate: invalidDates ? "" : fromDate, toDate: invalidDates ? "" : toDate, sortBy, direction: direction as "ASC" | "DESC" });
  const deletion = useMutation({ mutationFn: (id: number) => api.deleteTransaction(id), onSuccess: async () => {
    setDeleting(null); setPage(0); await invalidate(); toast.success("Transaction deleted");
  } });
  const change = (setter: (value: string) => void, value: string) => { setter(value); setPage(0); };
  const clear = () => { setSearch(""); setCategoryId(""); setType(""); setFromDate(""); setToDate(""); setPage(0); };
  const filtered = search || categoryId || type || fromDate || toDate;
  return <div className="page-enter"><PageHeader eyebrow="Your activity" title="Transactions" description="Every little detail, all in one place."
    action={<div className="flex flex-wrap gap-2"><Button variant="outline" disabled={exporting || invalidDates} onClick={() => {
      setExporting(true); void api.exportCsv({fromDate,toDate,categoryId,type,search:debounced}).then(blob => {
        const url=URL.createObjectURL(blob);const link=document.createElement("a");link.href=url;link.download="fintrack-transactions.csv";document.body.appendChild(link);link.click();link.remove();setTimeout(()=>URL.revokeObjectURL(url),1000);
      }).catch(error=>toast.error(error.message)).finally(()=>setExporting(false));
    }}><Download />{exporting ? "Exporting..." : "Export CSV"}</Button><Button onClick={() => setDialog({})}><Plus />Add transaction</Button></div>} />
    <Card><div className="flex flex-wrap gap-3 border-b p-4 sm:p-5"><div className="relative min-w-48 flex-1"><Search className="absolute left-3 top-3.5 size-4 text-muted-foreground" /><Input aria-label="Search transactions" placeholder="Search transactions..." className="pl-10" maxLength={255} value={search} onChange={event => change(setSearch, event.target.value)} /></div>
      <div className="flex items-center gap-2 text-muted-foreground"><SlidersHorizontal className="size-4" /><span className="sr-only">Filters</span></div>
      <select aria-label="Filter by category" className="select h-11! max-w-52" value={categoryId} onChange={event => change(setCategoryId, event.target.value)}><option value="">All categories</option>{categories.data?.map(category => <option key={category.id} value={category.id}>{category.name}</option>)}</select>
      <select aria-label="Filter by type" className="select h-11!" value={type} onChange={event => change(setType, event.target.value)}><option value="">All types</option><option value="INCOME">Income</option><option value="EXPENSE">Expense</option></select>
      <select aria-label="Sort transactions" className="select h-11!" value={sort} onChange={event => change(setSort, event.target.value)}>
        <option value="date:DESC">Newest date</option><option value="date:ASC">Oldest date</option><option value="amount:DESC">Highest amount</option><option value="amount:ASC">Lowest amount</option><option value="description:ASC">Description A–Z</option>
      </select>
      <div className="flex w-full flex-wrap items-center gap-3"><label className="flex items-center gap-2 text-[11px] text-muted-foreground">From<Input aria-label="From date" type="date" min="1000-01-01" max="9999-12-31" value={fromDate} className="h-9! w-36!" onChange={event => change(setFromDate, event.target.value)} /></label>
        <label className="flex items-center gap-2 text-[11px] text-muted-foreground">To<Input aria-label="To date" type="date" min="1000-01-01" max="9999-12-31" value={toDate} className="h-9! w-36!" onChange={event => change(setToDate, event.target.value)} /></label>
        {filtered && <Button variant="ghost" size="sm" onClick={clear}><X />Clear filters</Button>}
        <label className="ml-auto flex items-center gap-2 text-[11px] text-muted-foreground">Rows<select aria-label="Rows per page" value={size} className="select h-8!" onChange={event => { setSize(Number(event.target.value)); setPage(0); }}>{[10, 20, 50, 100].map(value => <option key={value}>{value}</option>)}</select></label>
      </div>
      {invalidDates && <div className="w-full"><FormError message="The start date must be on or before the end date." /></div>}
    </div>
    {invalidDates ? <EmptyState compact title="Check your date range" description="Choose an end date on or after the start date." />
      : transactions.isPending ? <div role="status" aria-label="Loading transactions" className="space-y-4 p-5">{[1,2,3,4,5].map(i => <Skeleton key={i} className="h-12" />)}</div>
      : transactions.isError ? <ErrorState error={transactions.error} retry={() => { void transactions.refetch(); }} />
      : !transactions.data.content.length ? <EmptyState compact title={filtered ? "No matching transactions" : "Start with your first transaction"} description={filtered ? "Try a different search or a broader date range." : "Add income or an expense to start building your financial picture."} action={!filtered && <Button size="sm" onClick={() => setDialog({})}><Plus />Add transaction</Button>} />
      : <TransactionTable transactions={transactions.data.content} onEdit={transaction => setDialog({ transaction })} onDelete={transaction => { deletion.reset(); setDeleting(transaction); }} />}
    {!invalidDates && transactions.data && <Pagination page={page} size={size} total={transactions.data.totalElements} pages={transactions.data.totalPages} onChange={setPage} pending={transactions.isFetching} />}
    </Card>
    {dialog && <TransactionDialog key={dialog.transaction?.id || "new"} open onOpenChange={open => { if (!open) setDialog(null); }} transaction={dialog.transaction} />}
    <ConfirmDelete open={!!deleting} onOpenChange={open => { if (!open) setDeleting(null); }} title="Delete this transaction?" description="This permanently removes the transaction and updates your financial totals and budget progress." pending={deletion.isPending} error={deletion.error} onConfirm={() => { if (deleting) deletion.mutate(deleting.id); }} />
  </div>;
}
