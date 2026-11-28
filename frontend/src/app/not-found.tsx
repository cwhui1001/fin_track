import Link from "next/link";
import { Button } from "@/components/ui/button";
export default function NotFound() {
  return <main className="flex min-h-dvh flex-col items-center justify-center gap-4 p-8 text-center">
    <p className="text-sm font-semibold text-primary">404</p><h1 className="text-2xl font-semibold">This page has moved on.</h1>
    <p className="text-sm text-muted-foreground">Let&apos;s get you back to your financial overview.</p>
    <Button asChild><Link href="/dashboard">Back to dashboard</Link></Button>
  </main>;
}
