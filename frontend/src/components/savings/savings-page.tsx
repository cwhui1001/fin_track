"use client";
import { useState } from "react";
import { useMutation, useQuery } from "@tanstack/react-query";
import { Pencil, Plus, Target, Trash2 } from "lucide-react";
import { toast } from "sonner";
import { api } from "@/lib/api";
import type { Goal } from "@/lib/contracts";
import { dateLabel, percentage } from "@/lib/format";
import { useFinance } from "@/hooks/use-finance";
import { useMoney } from "@/components/common/money-preferences";
import { PageHeader } from "@/components/common/page-header";
import { Pagination } from "@/components/common/pagination";
import { ConfirmDelete } from "@/components/common/confirm-delete";
import { EmptyState, ErrorState, Skeleton } from "@/components/common/states";
import { Button } from "@/components/ui/button";
import { Card } from "@/components/ui/card";
import { GoalDialog } from "./goal-dialog";
import { ContributionDialog } from "./contribution-dialog";
export function SavingsPage() {
 const [page,setPage] = useState(0); const [editing,setEditing] = useState<{goal?: Goal} | null>(null);
 const [activity,setActivity] = useState<Goal | null>(null); const [deleting,setDeleting] = useState<Goal | null>(null);
 const { prefix, enabled, invalidate } = useFinance(); const money = useMoney();
 const goals = useQuery({ queryKey: [...prefix,"goals",page], queryFn: ({signal}) => api.goals(page,signal), enabled });
 const deletion = useMutation({ mutationFn: api.deleteGoal, onSuccess: async () => { setDeleting(null);setPage(0); await invalidate(); toast.success("Goal deleted"); } });
 return <div className="page-enter"><PageHeader eyebrow="Make room for tomorrow" title="Savings goals" description="Track your intentions, one contribution at a time." action={<Button onClick={() => setEditing({})}><Plus />New goal</Button>} />
 <p className="mb-6 rounded-xl border bg-card p-4 text-xs text-muted-foreground">Savings allocations do not deduct from your transaction balance. Track actual money movements separately in Transactions.</p>
 {goals.isPending ? <Skeleton className="h-60" /> : goals.isError ? <ErrorState error={goals.error} retry={() => { void goals.refetch(); }} /> : !goals.data.content.length ? <EmptyState title="Your next goal starts here" description="Create a goal and build your savings history." action={<Button onClick={() => setEditing({})}>Create savings goal</Button>} /> : <div className="grid gap-5 md:grid-cols-2 xl:grid-cols-3">{goals.data.content.map(goal => <Card key={goal.id} className="min-w-0 space-y-4 p-5">
 <div className="flex items-start justify-between gap-3"><Target className="size-5 text-primary" /><div className="flex gap-1"><Button size="icon" variant="ghost" aria-label={"Edit "+goal.name} onClick={() => setEditing({goal})}><Pencil /></Button><Button size="icon" variant="ghost" aria-label={"Delete "+goal.name} onClick={() => { deletion.reset();setDeleting(goal); }}><Trash2 /></Button></div></div>
 <h2 className="break-words font-semibold">{goal.name}</h2><p className="break-words text-xs text-muted-foreground">{goal.description || "A little closer every day."}</p>
 <div className="flex flex-wrap justify-between gap-2 text-xs"><span className="font-semibold text-primary">{goal.status === "COMPLETED" ? "Completed" : "In progress"}</span><span>{percentage(goal.progressPercentage)}</span></div>
 <div role="progressbar" aria-label={goal.name+" progress"} aria-valuemin={0} aria-valuemax={100} aria-valuenow={Math.min(100,Number(goal.progressPercentage))} aria-valuetext={percentage(goal.progressPercentage)} className="h-2 overflow-hidden rounded-full bg-muted"><div className="h-full bg-primary" style={{width:Math.min(100,Number(goal.progressPercentage))+"%"}} /></div>
 <p className="break-words text-sm"><strong>{money(goal.savedAmount)}</strong> <span className="text-muted-foreground">of {money(goal.targetAmount)}</span></p><p className="text-xs text-muted-foreground">{money(goal.remainingAmount)} remaining · Target {dateLabel(goal.targetDate)}</p>
 <Button className="w-full" variant="outline" onClick={() => setActivity(goal)}>Manage contributions</Button>
 </Card>)}</div>}
 {goals.data && <Pagination page={page} size={12} total={goals.data.totalElements} pages={goals.data.totalPages} onChange={setPage} pending={goals.isFetching} />}
 {editing && <GoalDialog goal={editing.goal} onClose={() => setEditing(null)} />}{activity && <ContributionDialog goal={activity} onClose={() => setActivity(null)} />}
 <ConfirmDelete open={!!deleting} onOpenChange={open => { if(!open)setDeleting(null); }} title="Delete this savings goal?" description="This removes the goal and its allocation history. Transactions and account balance stay unchanged." pending={deletion.isPending} error={deletion.error} onConfirm={() => { if(deleting)deletion.mutate(deleting.id); }} />
 </div>;
}
