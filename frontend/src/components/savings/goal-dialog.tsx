"use client";
import { useForm } from "react-hook-form";
import { zodResolver } from "@hookform/resolvers/zod";
import { useMutation } from "@tanstack/react-query";
import { toast } from "sonner";
import { api } from "@/lib/api";
import type { Goal } from "@/lib/contracts";
import { goalFormSchema, type GoalValues } from "@/lib/validation";
import { today } from "@/lib/format";
import { useFinance } from "@/hooks/use-finance";
import { Field, applyFormError } from "@/components/common/form-field";
import { FormError } from "@/components/common/states";
import { Button } from "@/components/ui/button";
import { Input } from "@/components/ui/input";
import { Dialog, DialogContent, DialogHeader, DialogTitle, DialogDescription, DialogFooter } from "@/components/ui/dialog";
export function GoalDialog({ goal, onClose }: { goal?: Goal; onClose: () => void }) {
 const { invalidate } = useFinance();
 const form = useForm<GoalValues>({ resolver: zodResolver(goalFormSchema), defaultValues: {
  name: goal?.name || "", targetAmount: goal ? String(goal.targetAmount) : "", targetDate: goal?.targetDate || today(), description: goal?.description || "",
 } });
 const mutation = useMutation({ mutationFn: (values: GoalValues) => api.saveGoal(values, goal?.id), onSuccess: async () => {
  await invalidate(); toast.success(goal ? "Goal updated" : "Goal created"); onClose();
 }, onError: error => applyFormError(error, form.setError, ["name","targetAmount","targetDate","description"]) });
 return <Dialog open onOpenChange={mutation.isPending ? undefined : open => { if (!open) onClose(); }}><DialogContent><DialogHeader><DialogTitle>{goal ? "Edit savings goal" : "Create savings goal"}</DialogTitle><DialogDescription>Track a savings allocation. This does not change your transaction balance.</DialogDescription></DialogHeader>
 <form noValidate onSubmit={form.handleSubmit(value => mutation.mutate(value))} className="space-y-4">
 <Field id="goal-name" label="Goal name" error={form.formState.errors.name?.message}><Input id="goal-name" {...form.register("name")} /></Field>
 <Field id="goal-target" label="Target amount (MYR)" error={form.formState.errors.targetAmount?.message}><Input id="goal-target" inputMode="decimal" {...form.register("targetAmount")} /></Field>
 <Field id="goal-date" label="Target date" error={form.formState.errors.targetDate?.message}><Input id="goal-date" type="date" min="1000-01-01" max="9999-12-31" {...form.register("targetDate")} /></Field>
 <Field id="goal-description" label="Description" error={form.formState.errors.description?.message}><textarea id="goal-description" className="select min-h-20 w-full" maxLength={1000} {...form.register("description")} /></Field>
 <FormError message={form.formState.errors.root?.message} /><DialogFooter><Button type="button" variant="outline" disabled={mutation.isPending} onClick={onClose}>Cancel</Button><Button disabled={mutation.isPending}>{mutation.isPending ? "Saving..." : goal ? "Save goal" : "Create goal"}</Button></DialogFooter>
 </form></DialogContent></Dialog>;
}
