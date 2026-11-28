"use client";
import { useState } from "react";
import { useMutation } from "@tanstack/react-query";
import { useForm } from "react-hook-form";
import { zodResolver } from "@hookform/resolvers/zod";
import { ArrowDownLeft, ArrowUpRight, LoaderCircle, Pencil, Plus, Tags, Trash2 } from "lucide-react";
import { toast } from "sonner";
import { api } from "@/lib/api";
import type { Category, TransactionType } from "@/lib/contracts";
import { categoryFormSchema, type CategoryValues } from "@/lib/validation";
import { useCategories, useFinance } from "@/hooks/use-finance";
import { PageHeader } from "@/components/common/page-header";
import { Field, applyFormError } from "@/components/common/form-field";
import { ConfirmDelete } from "@/components/common/confirm-delete";
import { EmptyState, ErrorState, FormError, Skeleton } from "@/components/common/states";
import { TypeBadge } from "@/components/transactions/transaction-table";
import { Dialog, DialogContent, DialogDescription, DialogFooter, DialogHeader, DialogTitle } from "@/components/ui/dialog";
import { Button } from "@/components/ui/button";
import { Card } from "@/components/ui/card";
import { Input } from "@/components/ui/input";

function CategoryDialog({ category, type, onClose }: { category?: Category; type: TransactionType; onClose: () => void }) {
  const { invalidate } = useFinance();
  const form = useForm<CategoryValues>({ resolver: zodResolver(categoryFormSchema), defaultValues: { name: category?.name || "", type: category?.type || type } });
  const mutation = useMutation({ mutationFn: (values: CategoryValues) => api.saveCategory(values, category?.id),
    onSuccess: async () => { await invalidate(); toast.success(category ? "Category updated" : "Category created"); onClose(); },
    onError: error => applyFormError(error, form.setError, ["name", "type"]) });
  return <Dialog open onOpenChange={mutation.isPending ? undefined : open => { if (!open) onClose(); }}><DialogContent><DialogHeader>
    <DialogTitle>{category ? "Edit category" : "Create category"}</DialogTitle><DialogDescription>Give your income and spending a place to belong.</DialogDescription>
  </DialogHeader><form noValidate onSubmit={form.handleSubmit(values => mutation.mutate(values))} className="space-y-4">
    <Field id="category-name" label="Category name" error={form.formState.errors.name?.message}><Input id="category-name" placeholder="e.g. Home & living" maxLength={100} {...form.register("name")} /></Field>
    <Field id="category-type" label="Type" error={form.formState.errors.type?.message} hint={category ? "A category's type cannot change while it is used by transactions or budgets." : undefined}>
      <select id="category-type" className="select h-11!" {...form.register("type")}><option value="EXPENSE">Expense</option><option value="INCOME">Income</option></select></Field>
    <FormError message={form.formState.errors.root?.message} />
    <DialogFooter><Button type="button" variant="outline" disabled={mutation.isPending} onClick={onClose}>Cancel</Button><Button type="submit" disabled={mutation.isPending}>{mutation.isPending && <LoaderCircle className="animate-spin" />}{category ? "Save changes" : "Create category"}</Button></DialogFooter>
  </form></DialogContent></Dialog>;
}
export function CategoriesPage() {
  const categories = useCategories(); const { invalidate } = useFinance();
  const [filter, setFilter] = useState<"" | TransactionType>("");
  const [dialog, setDialog] = useState<{ category?: Category } | null>(null);
  const [deleting, setDeleting] = useState<Category | null>(null);
  const deletion = useMutation({ mutationFn: (id: number) => api.deleteCategory(id), onSuccess: async () => {
    setDeleting(null); await invalidate(); toast.success("Category deleted");
  } });
  const filtered = categories.data?.filter(category => !filter || category.type === filter);
  return <div className="page-enter"><PageHeader eyebrow="A place for everything" title="Categories" description="Organize your money in a way that makes sense to you."
    action={<Button onClick={() => setDialog({})}><Plus />Create category</Button>} />
    <div className="mb-6 flex flex-wrap items-center justify-between gap-3"><div className="inline-flex gap-1 rounded-lg border bg-card p-1">{([{ value: "", label: "All categories" }, { value: "EXPENSE", label: "Expenses" }, { value: "INCOME", label: "Income" }] as const).map(item =>
      <Button key={item.value} size="sm" variant={filter === item.value ? "secondary" : "ghost"} aria-pressed={filter === item.value} onClick={() => setFilter(item.value)}>{item.label}</Button>)}</div>
      {filtered && <p className="text-xs text-muted-foreground">{filtered.length} {filtered.length === 1 ? "category" : "categories"}</p>}
    </div>
    {categories.isPending ? <div role="status" aria-label="Loading categories" className="grid gap-4 sm:grid-cols-2 xl:grid-cols-3">{[1,2,3,4,5,6].map(i => <Skeleton key={i} className="h-40 rounded-xl" />)}</div>
      : categories.isError ? <ErrorState error={categories.error} retry={() => { void categories.refetch(); }} />
      : !filtered?.length ? <EmptyState title="A fresh page for your categories" description="Create a category to start organizing your transactions." action={<Button size="sm" onClick={() => setDialog({})}><Plus />Create category</Button>} />
      : <div className="grid gap-4 sm:grid-cols-2 xl:grid-cols-3">{filtered.map(category => <Card key={category.id} className="group p-5 transition-colors hover:border-primary/30">
        <div className="mb-5 flex items-start justify-between"><span className="rounded-xl bg-primary/8 p-3 text-primary">{category.type === "INCOME" ? <ArrowDownLeft className="size-5" /> : <ArrowUpRight className="size-5" />}</span>
          <div className="flex gap-0.5"><Button variant="ghost" size="icon" aria-label={"Edit " + category.name} onClick={() => setDialog({ category })}><Pencil className="size-3.5!" /></Button><Button variant="ghost" size="icon" aria-label={"Delete " + category.name} className="hover:text-destructive" onClick={() => { deletion.reset(); setDeleting(category); }}><Trash2 className="size-3.5!" /></Button></div></div>
        <h2 className="mb-2 truncate text-sm font-semibold" title={category.name}>{category.name}</h2><TypeBadge type={category.type} />
      </Card>)}</div>}
    <p className="mt-6 flex items-center gap-2 text-[11px] text-muted-foreground"><Tags className="size-3.5" />Categories stay separate for income and expenses.</p>
    {dialog && <CategoryDialog key={dialog.category?.id || "new"} category={dialog.category} type={filter || "EXPENSE"} onClose={() => setDialog(null)} />}
    <ConfirmDelete open={!!deleting} onOpenChange={open => { if (!open) setDeleting(null); }} title="Delete this category?"
      description="Only unused categories can be deleted. A category linked to transactions or budgets will be kept."
      pending={deletion.isPending} error={deletion.error} onConfirm={() => { if (deleting) deletion.mutate(deleting.id); }} />
  </div>;
}
