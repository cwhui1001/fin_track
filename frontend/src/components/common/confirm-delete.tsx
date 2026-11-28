"use client";
import { LoaderCircle, Trash2 } from "lucide-react";
import { AlertDialog, AlertDialogAction, AlertDialogCancel, AlertDialogContent, AlertDialogDescription, AlertDialogTitle } from "@/components/ui/alert-dialog";
import { FormError } from "@/components/common/states";
export function ConfirmDelete({ open, onOpenChange, title, description, pending, error, onConfirm }: {
  open: boolean; onOpenChange: (open: boolean) => void; title: string; description: string;
  pending: boolean; error?: Error | null; onConfirm: () => void;
}) {
  return <AlertDialog open={open} onOpenChange={pending ? undefined : onOpenChange}><AlertDialogContent>
    <div className="mb-4 inline-flex rounded-full bg-destructive/10 p-3 text-destructive"><Trash2 className="size-5" /></div>
    <AlertDialogTitle>{title}</AlertDialogTitle><AlertDialogDescription>{description}</AlertDialogDescription>
    <div className="mt-4"><FormError message={error?.message} /></div>
    <div className="mt-6 flex justify-end gap-2"><AlertDialogCancel disabled={pending}>Cancel</AlertDialogCancel>
      <AlertDialogAction disabled={pending} onClick={event => { event.preventDefault(); onConfirm(); }}>
        {pending && <LoaderCircle className="size-4 animate-spin" />} {pending ? "Deleting..." : "Delete"}
      </AlertDialogAction></div>
  </AlertDialogContent></AlertDialog>;
}
