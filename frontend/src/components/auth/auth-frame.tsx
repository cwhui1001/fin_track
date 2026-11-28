"use client";
import Link from "next/link";
import { useEffect } from "react";
import { useRouter } from "next/navigation";
import { ArrowUpRight, ChartNoAxesCombined, CircleDollarSign, ShieldCheck, WalletCards } from "lucide-react";
import { useAuth } from "@/components/auth/auth-provider";
import { ErrorState } from "@/components/common/states";

export function AuthFrame({ children }: { children: React.ReactNode }) {
  const { user, loading, error, retry } = useAuth();
  const router = useRouter();
  useEffect(() => { if (user) router.replace("/dashboard"); }, [user, router]);
  return <main className="grid min-h-dvh bg-card lg:grid-cols-[.95fr_1.05fr]">
    <section className="relative hidden overflow-hidden bg-[#103b2b] p-12 text-white lg:flex lg:flex-col xl:p-16">
      <div className="pointer-events-none absolute -right-40 top-28 size-[600px] rounded-full border border-white/5" />
      <div className="pointer-events-none absolute -right-20 top-48 size-[440px] rounded-full border border-white/5" />
      <Link href="/" className="relative flex w-fit items-center gap-2.5 text-xl font-semibold tracking-tight"><span className="flex size-9 items-center justify-center rounded-xl bg-[#64d9a0] text-[#123b29]"><WalletCards className="size-5" /></span>FinTrack<span className="text-[#64d9a0]">.</span></Link>
      <div className="relative my-auto py-16">
        <span className="mb-6 inline-flex items-center gap-2 rounded-full border border-white/15 px-3 py-1.5 text-[10px] uppercase tracking-[.12em] text-emerald-100"><span className="size-1.5 rounded-full bg-[#7fe1b0]" />A little clarity goes a long way</span>
        <h2 className="max-w-md text-5xl font-medium leading-[1.13] tracking-[-.045em] xl:text-[60px]">Make room for<br />what <span className="text-[#86e0b4]">matters.</span></h2>
        <p className="mt-6 max-w-sm text-sm leading-7 text-emerald-50/65">Bring your income, spending, and goals into focus. A calmer way to take care of your money.</p>
        <div className="mt-10 max-w-sm space-y-3">
          {[{ Icon: ChartNoAxesCombined, title: "See the whole picture", text: "Know where your money comes and goes." },
            { Icon: CircleDollarSign, title: "Plan with intention", text: "Monthly budgets that keep you on track." }].map(({ Icon, title, text }) =>
            <div key={title} className="flex items-center gap-4 rounded-xl border border-white/10 bg-white/[.045] p-4"><span className="rounded-lg bg-white/10 p-2.5 text-[#93e3ba]"><Icon className="size-5" /></span><div><p className="text-xs font-semibold">{title}</p><p className="mt-1 text-[11px] text-emerald-50/55">{text}</p></div><ArrowUpRight className="ml-auto size-4 text-white/30" /></div>)}
        </div>
      </div>
      <p className="relative flex items-center gap-2 text-[11px] text-emerald-50/50"><ShieldCheck className="size-3.5" />Your personal financial workspace.</p>
    </section>
    <section className="flex min-w-0 flex-col justify-center px-6 py-12 sm:px-12">
      <Link href="/" className="mx-auto mb-10 flex items-center gap-2 text-xl font-semibold tracking-tight lg:hidden"><WalletCards className="size-6 text-primary" />FinTrack.</Link>
      <div className="mx-auto w-full max-w-[380px]">{error ? <ErrorState error={error} retry={retry} /> : loading || user
        ? <div role="status" className="py-24 text-center text-sm text-muted-foreground">Opening your workspace...</div> : children}</div>
      <p className="mx-auto mt-10 text-center text-[11px] text-muted-foreground">A clearer relationship with your money.</p>
    </section>
  </main>;
}
