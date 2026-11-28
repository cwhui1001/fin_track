"use client";
import { Button } from "@/components/ui/button";
export default function ErrorPage({ reset }: { reset: () => void }) {
  return <div role="alert" className="mx-auto my-20 max-w-md space-y-4 rounded-xl border bg-card p-8 text-center">
    <h1 className="text-lg font-semibold">Something didn&apos;t load correctly.</h1>
    <p className="text-sm text-muted-foreground">Please try again. Your saved information is safe.</p><Button onClick={reset}>Try again</Button>
  </div>;
}
