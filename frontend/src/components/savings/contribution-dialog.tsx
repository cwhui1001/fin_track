"use client";
import { useState } from "react";
import { useForm } from "react-hook-form";
import { zodResolver } from "@hookform/resolvers/zod";
import { useMutation, useQuery } from "@tanstack/react-query";
import { toast } from "sonner";
import { api } from "@/lib/api";
import type { Goal } from "@/lib/contracts";
import { contributionFormSchema, type ContributionValues } from "@/lib/validation";
import { useFinance } from "@/hooks/use-finance";
import { useMoney } from "@/components/common/money-preferences";
import { Field, applyFormError } from "@/components/common/form-field";
import { EmptyState, ErrorState, FormError, Skeleton } from "@/components/common/states";
import { Pagination } from "@/components/common/pagination";
import { Button } from "@/components/ui/button";
import { Input } from "@/components/ui/input";
import { Dialog, DialogContent, DialogHeader, DialogTitle, DialogDescription } from "@/components/ui/dialog";
export function ContributionDialog({ goal, onClose }: { goal: Goal; onClose: () => void }) {
 const { prefix, invalidate, enabled } = useFinance(); const money = useMoney(); const [page, setPage] = useState(0);
 const history = useQuery({ queryKey: [...prefix, "history", goal.id, page], queryFn: ({ signal }) => api.history(goal.id, page, signal), enabled });
 const form = useForm<ContributionValues>({ resolver: zodResolver(contributionFormSchema), defaultValues: { kind: "CONTRIBUTION", amount: "", note: "" } });
 const mutation = useMutation({ mutationFn: (values: ContributionValues) => api.allocate(goal.id, values), onSuccess: async () => {
  form.reset({ kind: "CONTRIBUTION", amount: "", note: "" }); setPage(0); await invalidate(); toast.success("Savings allocation recorded");
 }, onError: error => applyFormError(error, form.setError, ["amount","note","kind"]) });
 return <Dialog open onOpenChange={mutation.isPending ? undefined : open => { if (!open) onClose(); }}><DialogContent><DialogHeader><DialogTitle>{goal.name}: savings activity</DialogTitle><DialogDescription>Allocations are tracked separately from your balance. Withdrawals cannot exceed saved funds.</DialogDescription></DialogHeader>
 <form noValidate onSubmit={form.handleSubmit(value => mutation.mutate(value))} className="space-y-4">
 <Field id="allocation-kind" label="Activity"><select id="allocation-kind" className="select w-full" {...form.register("kind")}><option value="CONTRIBUTION">Add contribution</option><option value="WITHDRAWAL">Withdraw contribution</option></select></Field>
 <Field id="allocation-amount" label="Allocation amount (MYR)" error={form.formState.errors.amount?.message}><Input id="allocation-amount" inputMode="decimal" {...form.register("amount")} /></Field>
 <Field id="allocation-note" label="Note" error={form.formState.errors.note?.message}><Input id="allocation-note" maxLength={255} {...form.register("note")} /></Field>
 <FormError message={form.formState.errors.root?.message} /><Button disabled={mutation.isPending}>{mutation.isPending ? "Recording..." : "Record activity"}</Button></form>
 <h3 className="mt-5 text-sm font-semibold">Contribution history</h3>
 {history.isPending ? <Skeleton className="h-20" /> : history.isError ? <ErrorState error={history.error} retry={() => { void history.refetch(); }} /> : !history.data.content.length ? <EmptyState compact title="No allocations yet" description="Record your first contribution above." /> : <ul className="divide-y">{history.data.content.map(row => <li key={row.id} className="py-3 text-xs"><div className="flex justify-between gap-2"><strong>{row.kind === "CONTRIBUTION" ? "Added" : "Withdrawn"} {money(row.amount)}</strong><span>{new Intl.DateTimeFormat("en-MY", { dateStyle: "medium" }).format(new Date(row.createdAt))}</span></div><p className="mt-1 break-words text-muted-foreground">{row.note || "No note"} · Saved after: {money(row.balanceAfter)}</p></li>)}</ul>}
 {history.data && <Pagination page={page} size={10} total={history.data.totalElements} pages={history.data.totalPages} onChange={setPage} pending={history.isFetching} />}
 </DialogContent></Dialog>;
}
