"use client";
import Link from "next/link";
import { usePathname, useRouter } from "next/navigation";
import { useEffect, useState } from "react";
import { useTheme } from "next-themes";
import * as Dropdown from "@radix-ui/react-dropdown-menu";
import { ArrowDownUp, ChartNoAxesCombined, ChevronDown, ChevronRight, CircleDollarSign, LayoutDashboard,
  Target, LogOut, Menu, Moon, Settings, ShieldCheck, Sun, Tags, WalletCards } from "lucide-react";
import { toast } from "sonner";
import { api } from "@/lib/api";
import { useAuth } from "@/components/auth/auth-provider";
import { PageLoading, ErrorState } from "@/components/common/states";
import { Button } from "@/components/ui/button";
import { Dialog, DialogContent, DialogTitle, DialogDescription } from "@/components/ui/dialog";
import { cn } from "@/lib/utils";
import { initials } from "@/lib/format";

export const navigation = [
  { href: "/dashboard", label: "Dashboard", Icon: LayoutDashboard },
  { href: "/transactions", label: "Transactions", Icon: ArrowDownUp },
  { href: "/categories", label: "Categories", Icon: Tags },
  { href: "/budgets", label: "Budgets", Icon: CircleDollarSign },
  { href: "/savings", label: "Savings goals", Icon: Target },
  { href: "/analytics", label: "Analytics", Icon: ChartNoAxesCombined },
  { href: "/settings", label: "Settings", Icon: Settings },
];
function Brand() {
  return <Link href="/dashboard" className="flex items-center gap-2.5 text-[22px] font-bold tracking-[-.045em]">
    <span className="flex size-9 items-center justify-center rounded-[11px] bg-primary text-primary-foreground"><WalletCards className="size-[19px]" /></span>
    <span>FinTrack<span className="text-primary">.</span></span>
  </Link>;
}
function SideContent({ onNavigate }: { onNavigate?: () => void }) {
  const path = usePathname(); const { user, logout } = useAuth(); const [signingOut, setSigningOut] = useState(false);
  return <><div className="px-6 pb-9 pt-8"><Brand /></div>
    <p className="mb-3 px-7 text-[9px] font-semibold uppercase tracking-[.18em] text-muted-foreground">Workspace</p>
    <nav aria-label="Main navigation" className="space-y-1 px-4">{navigation.map(({ href, label, Icon }) =>
      <Link key={href} href={href} onClick={onNavigate} aria-current={path === href ? "page" : undefined}
        className={cn("flex h-11 items-center gap-3 rounded-lg px-3 text-[13px] font-medium transition-colors",
          path === href ? "bg-primary/10 text-primary" : "text-muted-foreground hover:bg-muted hover:text-foreground")}>
        <Icon className="size-[18px]" strokeWidth={path === href ? 2 : 1.7} />{label}{path === href && <span className="ml-auto size-1.5 rounded-full bg-primary" />}
      </Link>)}</nav>
    <div className="mt-auto px-5 pb-5">
      <div className="mb-6 rounded-xl border bg-background/70 p-4"><ChartNoAxesCombined className="mb-2.5 size-5 text-primary" /><p className="text-xs font-semibold">Small steps. Clearer goals.</p><p className="mt-1.5 text-[11px] leading-5 text-muted-foreground">A regular check-in makes all the difference.</p></div>
      <Dropdown.Root><Dropdown.Trigger asChild><button className="flex w-full items-center gap-2.5 rounded-lg p-1.5 text-left hover:bg-muted" aria-label="Account menu">
        <span className="flex size-9 shrink-0 items-center justify-center rounded-full bg-primary/12 text-xs font-semibold text-primary">{initials(user?.name || "")}</span>
        <span className="min-w-0 flex-1"><span className="block truncate text-xs font-semibold">{user?.name}</span><span className="block truncate pt-0.5 text-[10px] text-muted-foreground">Personal account</span></span><ChevronDown className="size-3.5 text-muted-foreground" />
      </button></Dropdown.Trigger><Dropdown.Portal><Dropdown.Content side="top" align="start" sideOffset={10} className="z-50 min-w-56 rounded-xl border bg-card p-1.5 shadow-lg">
        <p className="truncate px-3 py-2 text-xs text-muted-foreground">{user?.email}</p><Dropdown.Separator className="my-1 h-px bg-border" />
        <Dropdown.Item asChild><Link className="flex items-center gap-2 rounded-md px-3 py-2 text-xs outline-none focus:bg-muted" href="/settings"><Settings className="size-4" />Account settings</Link></Dropdown.Item>
        <Dropdown.Item disabled={signingOut} className="flex cursor-pointer items-center gap-2 rounded-md px-3 py-2 text-xs text-destructive outline-none focus:bg-destructive/10 data-disabled:opacity-50"
          onSelect={event => { event.preventDefault(); setSigningOut(true); void logout().catch(error => { toast.error(error.message); setSigningOut(false); }); }}><LogOut className="size-4" />{signingOut ? "Signing out..." : "Sign out"}</Dropdown.Item>
      </Dropdown.Content></Dropdown.Portal></Dropdown.Root>
    </div>
  </>;
}
export function AppShell({ children }: { children: React.ReactNode }) {
  const { user, loading, error, retry, updateUser } = useAuth(); const router = useRouter(); const path = usePathname();
  const { setTheme, resolvedTheme } = useTheme(); const [mobile, setMobile] = useState(false);
  useEffect(() => { if (!loading && !error && !user) router.replace("/login?next=" + encodeURIComponent(path)); }, [loading, error, user, path, router]);
  if (loading || !user) return <main className="mx-auto max-w-5xl p-8">{error ? <ErrorState error={error} retry={retry} /> : <PageLoading />}</main>;
  return <div className="min-h-dvh">
    <a href="#main-content" className="sr-only focus:not-sr-only focus:fixed focus:left-4 focus:top-4 focus:z-[100] focus:rounded-lg focus:bg-primary focus:p-3 focus:text-primary-foreground">Skip to content</a>
    <aside className="fixed inset-y-0 left-0 z-30 hidden w-[232px] flex-col border-r bg-card lg:flex"><SideContent /></aside>
    <div className="lg:pl-[232px]">
      <header className="sticky top-0 z-20 flex h-[76px] items-center justify-between gap-3 border-b bg-card/95 px-5 backdrop-blur-sm sm:px-8">
        <div className="flex items-center gap-3"><Button variant="ghost" size="icon" className="lg:hidden" aria-label="Open navigation" onClick={() => setMobile(true)}><Menu /></Button>
          <div className="hidden items-center gap-2 text-xs text-muted-foreground sm:flex"><span>Personal finance</span><ChevronRight className="size-3" /><span className="font-medium text-foreground">{navigation.find(item => item.href === path)?.label || "Workspace"}</span></div>
          <span className="text-lg font-bold tracking-tight sm:hidden">FinTrack<span className="text-primary">.</span></span>
        </div>
        <div className="flex items-center gap-3"><span className="hidden items-center gap-1.5 text-[10px] text-muted-foreground md:flex"><ShieldCheck className="size-3.5 text-primary" />Personal workspace</span>
          <span className="hidden h-4 w-px bg-border md:block" /><span className="rounded-md bg-muted px-2 py-1 text-[10px] font-semibold tracking-wide">MYR</span>
          <Button variant="ghost" size="icon" aria-label="Toggle light and dark theme" onClick={() => { const theme = resolvedTheme === "dark" ? "LIGHT" : "DARK"; void api.preferences({theme,defaultCurrency:"MYR",currencyDisplay:user.currencyDisplay}).then(updated => { updateUser(updated);setTheme(theme.toLowerCase()); }).catch(error => toast.error(error.message)); }}><Sun className="dark:hidden" /><Moon className="hidden dark:block" /></Button>
        </div>
      </header>
      <main id="main-content" className="mx-auto max-w-[1536px] px-5 py-7 sm:px-8 sm:py-8">{children}</main>
      <footer className="mx-auto flex max-w-[1536px] items-center justify-between px-5 pb-7 text-[10px] text-muted-foreground/75 sm:px-8"><span>FinTrack · A little more clarity.</span><span>Made for your everyday.</span></footer>
    </div>
    <Dialog open={mobile} onOpenChange={setMobile}><DialogContent className="left-0 top-0 flex h-dvh max-h-none w-72 max-w-72 translate-x-0 translate-y-0 flex-col rounded-none border-y-0 border-l-0 p-0">
      <DialogTitle className="sr-only">Navigation</DialogTitle><DialogDescription className="sr-only">Your FinTrack workspace pages</DialogDescription><SideContent onNavigate={() => setMobile(false)} />
    </DialogContent></Dialog>
  </div>;
}
