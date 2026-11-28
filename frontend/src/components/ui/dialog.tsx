"use client";
import * as React from "react";
import * as Primitive from "@radix-ui/react-dialog";
import { X } from "lucide-react";
import { cn } from "@/lib/utils";
export const Dialog = Primitive.Root;
export const DialogTrigger = Primitive.Trigger;
export const DialogClose = Primitive.Close;
export function DialogContent({ className, children, ...props }: React.ComponentProps<typeof Primitive.Content>) {
  return <Primitive.Portal><Primitive.Overlay className="fixed inset-0 z-50 bg-black/35 backdrop-blur-[2px]" />
    <Primitive.Content className={cn("fixed left-1/2 top-1/2 z-50 max-h-[90dvh] w-[calc(100%_-_2rem)] max-w-md -translate-x-1/2 -translate-y-1/2 overflow-y-auto rounded-2xl border bg-card p-6 shadow-xl", className)} {...props}>
      {children}<Primitive.Close className="absolute right-4 top-4 rounded-md p-1 text-muted-foreground hover:bg-muted" aria-label="Close dialog"><X className="size-4" /></Primitive.Close>
    </Primitive.Content></Primitive.Portal>;
}
export function DialogHeader({ children }: { children: React.ReactNode }) { return <div className="mb-6 space-y-1.5 pr-5">{children}</div>; }
export function DialogTitle(props: React.ComponentProps<typeof Primitive.Title>) { return <Primitive.Title className="text-lg font-semibold tracking-tight" {...props} />; }
export function DialogDescription(props: React.ComponentProps<typeof Primitive.Description>) { return <Primitive.Description className="text-sm text-muted-foreground leading-relaxed" {...props} />; }
export function DialogFooter({ children }: { children: React.ReactNode }) { return <div className="mt-6 flex justify-end gap-2">{children}</div>; }
