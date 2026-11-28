"use client";
import { AlertCircle, CircleDashed, RefreshCw } from "lucide-react";
import { Button } from "@/components/ui/button";
import { cn } from "@/lib/utils";

export function Skeleton({ className }: { className?: string }) {
  return <div className={cn("animate-pulse rounded-md bg-muted", className)} />;
}
export function PageLoading() {
  return <div role="status" aria-label="Loading page" className="space-y-6 p-1">
    <span className="sr-only">Loading your workspace...</span><Skeleton className="h-8 w-52" />
    <div className="grid grid-cols-2 gap-4 xl:grid-cols-4">{Array.from({ length: 4 }, (_, i) => <Skeleton key={i} className="h-36 rounded-xl" />)}</div>
    <Skeleton className="h-80 rounded-xl" />
  </div>;
}
export function ErrorState({ error, retry }: { error?: Error | null; retry?: () => void }) {
  return <div role="alert" className="flex flex-col items-center justify-center gap-3 rounded-xl border border-destructive/20 bg-card px-6 py-12 text-center">
    <div className="rounded-full bg-destructive/10 p-3 text-destructive"><AlertCircle className="size-5" /></div>
    <h2 className="font-semibold">We couldn&apos;t load this just yet.</h2>
    <p className="max-w-sm text-sm text-muted-foreground">{error?.message || "Please try again in a moment."}</p>
    {retry && <Button variant="outline" size="sm" onClick={retry}><RefreshCw />Try again</Button>}
  </div>;
}
export function EmptyState({ title, description, action, compact = false }: {
  title: string; description: string; action?: React.ReactNode; compact?: boolean;
}) {
  return <div className={cn("flex flex-col items-center justify-center gap-2 text-center", compact ? "min-h-48 px-4 py-6" : "min-h-72 rounded-xl border border-dashed bg-card px-6 py-12")}>
    <div className="mb-2 rounded-full bg-muted p-3 text-muted-foreground"><CircleDashed className="size-6" /></div>
    <h3 className="text-sm font-semibold">{title}</h3><p className="max-w-xs text-xs leading-relaxed text-muted-foreground">{description}</p>
    {action && <div className="mt-3">{action}</div>}
  </div>;
}
export function FormError({ message }: { message?: string }) {
  return message ? <p role="alert" className="rounded-lg border border-destructive/20 bg-destructive/5 px-3 py-2.5 text-xs leading-relaxed text-destructive">{message}</p> : null;
}
