"use client";
import { useEffect } from "react";
import { useForm, useWatch } from "react-hook-form";
import { zodResolver } from "@hookform/resolvers/zod";
import { useMutation } from "@tanstack/react-query";
import { LoaderCircle } from "lucide-react";
import { toast } from "sonner";
import { api } from "@/lib/api";
import { today } from "@/lib/format";
import { transactionFormSchema, type TransactionValues } from "@/lib/validation";
import type { Transaction } from "@/lib/contracts";
import { useCategories, useFinance } from "@/hooks/use-finance";
import { Field, applyFormError } from "@/components/common/form-field";
import { FormError } from "@/components/common/states";
import { Dialog, DialogContent, DialogHeader, DialogTitle, DialogDescription, DialogFooter } from "@/components/ui/dialog";
import { Button } from "@/components/ui/button";
import { Input } from "@/components/ui/input";

export function TransactionDialog({ open, onOpenChange, transaction }: {
  open: boolean; onOpenChange: (open: boolean) => void; transaction?: Transaction;
}) {
  const categories = useCategories(); const { invalidate } = useFinance();
  const form = useForm<TransactionValues>({ resolver: zodResolver(transactionFormSchema), defaultValues: {
    description: transaction?.description || "", amount: transaction ? String(transaction.amount) : "",
    type: transaction?.type || "EXPENSE", transactionDate: transaction?.transactionDate || today(),
    categoryId: transaction ? String(transaction.category.id) : "",
  } });
  const type = useWatch({ control: form.control, name: "type" });
  const categoryId = useWatch({ control: form.control, name: "categoryId" });
  const matching = categories.data?.filter(category => category.type === type) || [];
  useEffect(() => {
    if (categories.data && categoryId && !categories.data.some(category => category.id === Number(categoryId) && category.type === type)) {
      form.setValue("categoryId", "");
    }
  }, [type, categoryId, categories.data, form]);
  const mutation = useMutation({ mutationFn: (values: TransactionValues) => api.saveTransaction({
    ...values, categoryId: Number(values.categoryId),
  }, transaction?.id), onSuccess: async () => {
    await invalidate(); toast.success(transaction ? "Transaction updated" : "Transaction added"); onOpenChange(false);
  }, onError: error => applyFormError(error, form.setError, ["description", "amount", "type", "transactionDate", "categoryId"]) });
  return <Dialog open={open} onOpenChange={mutation.isPending ? undefined : onOpenChange}><DialogContent>
    <DialogHeader><DialogTitle>{transaction ? "Edit transaction" : "Add transaction"}</DialogTitle><DialogDescription>A little detail today. A clearer picture tomorrow.</DialogDescription></DialogHeader>
    <form onSubmit={form.handleSubmit(values => mutation.mutate(values))} noValidate className="space-y-4">
      <Field id="tx-description" label="Description" error={form.formState.errors.description?.message}><Input id="tx-description" placeholder="What was it for?" maxLength={255} {...form.register("description")} /></Field>
      <div className="grid grid-cols-2 gap-4"><Field id="tx-amount" label="Amount" error={form.formState.errors.amount?.message}><div className="relative"><span className="absolute left-3 top-3 text-xs text-muted-foreground">RM</span><Input id="tx-amount" inputMode="decimal" placeholder="0.00" className="pl-11" {...form.register("amount")} /></div></Field>
        <Field id="tx-type" label="Type" error={form.formState.errors.type?.message}><select id="tx-type" className="select h-11!" {...form.register("type")}><option value="EXPENSE">Expense</option><option value="INCOME">Income</option></select></Field></div>
      <Field id="tx-category" label="Category" error={form.formState.errors.categoryId?.message}><select id="tx-category" className="select h-11!" disabled={categories.isPending} {...form.register("categoryId")}><option value="">{categories.isPending ? "Loading categories..." : "Select category"}</option>{matching.map(category => <option key={category.id} value={category.id}>{category.name}</option>)}</select></Field>
      {categories.isError && <FormError message={categories.error.message} />}
      {!categories.isPending && !categories.isError && matching.length === 0 && <p className="text-xs text-muted-foreground">Create a matching category on the Categories page first.</p>}
      <Field id="tx-date" label="Date" error={form.formState.errors.transactionDate?.message}><Input id="tx-date" type="date" min="1000-01-01" max="9999-12-31" {...form.register("transactionDate")} /></Field>
      <FormError message={form.formState.errors.root?.message} />
      <DialogFooter><Button type="button" variant="outline" disabled={mutation.isPending} onClick={() => onOpenChange(false)}>Cancel</Button><Button type="submit" disabled={mutation.isPending || categories.isPending || categories.isError}>{mutation.isPending && <LoaderCircle className="animate-spin" />}{transaction ? "Save changes" : "Add transaction"}</Button></DialogFooter>
    </form>
  </DialogContent></Dialog>;
}
