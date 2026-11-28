"use client";
import * as React from "react";
import * as Primitive from "@radix-ui/react-alert-dialog";
import { buttonVariants } from "@/components/ui/button";
export const AlertDialog = Primitive.Root;
export function AlertDialogContent({ children }: { children: React.ReactNode }) {
  return <Primitive.Portal><Primitive.Overlay className="fixed inset-0 z-50 bg-black/35 backdrop-blur-[2px]" />
    <Primitive.Content className="fixed left-1/2 top-1/2 z-50 w-[calc(100%_-_2rem)] max-w-sm -translate-x-1/2 -translate-y-1/2 rounded-2xl border bg-card p-6 shadow-xl">{children}</Primitive.Content>
  </Primitive.Portal>;
}
export function AlertDialogTitle(props: React.ComponentProps<typeof Primitive.Title>) { return <Primitive.Title className="text-lg font-semibold tracking-tight" {...props} />; }
export function AlertDialogDescription(props: React.ComponentProps<typeof Primitive.Description>) { return <Primitive.Description className="mt-2 text-sm leading-relaxed text-muted-foreground" {...props} />; }
export function AlertDialogCancel(props: React.ComponentProps<typeof Primitive.Cancel>) { return <Primitive.Cancel className={buttonVariants({ variant: "outline" })} {...props} />; }
export function AlertDialogAction(props: React.ComponentProps<typeof Primitive.Action>) { return <Primitive.Action className={buttonVariants({ variant: "destructive" })} {...props} />; }
