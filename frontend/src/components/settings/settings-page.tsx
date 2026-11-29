"use client";
import { useState } from "react";
import { useForm } from "react-hook-form";
import { zodResolver } from "@hookform/resolvers/zod";
import { useMutation } from "@tanstack/react-query";
import { useTheme } from "next-themes";
import { Laptop, LoaderCircle, LogOut, Moon, ShieldCheck, Sun, UserRound } from "lucide-react";
import { toast } from "sonner";
import { SecurityPreferences } from "./security-preferences";
import { useAuth } from "@/components/auth/auth-provider";
import { api } from "@/lib/api";
import { profileSchema, type ProfileValues } from "@/lib/validation";
import { initials } from "@/lib/format";
import { Field, applyFormError } from "@/components/common/form-field";
import { PasswordInput } from "@/components/common/password-input";
import { FormError } from "@/components/common/states";
import { PageHeader } from "@/components/common/page-header";
import { Button } from "@/components/ui/button";
import { Card } from "@/components/ui/card";
import { Input } from "@/components/ui/input";

export function SettingsPage() {
  const { user, updateUser, logout } = useAuth(); const { theme, setTheme } = useTheme();
  const [signingOut, setSigningOut] = useState(false);
  const form = useForm<ProfileValues>({ resolver: zodResolver(profileSchema), defaultValues: {
    name: user?.name || "", email: user?.email || "", currentPassword: "",
  } });
  const mutation = useMutation({ mutationFn: (values: ProfileValues) => api.profile(values), onSuccess: updated => {
    updateUser(updated); form.reset({ name: updated.name, email: updated.email, currentPassword: "" }); toast.success("Profile updated");
  }, onError: error => applyFormError(error, form.setError, ["name", "email", "currentPassword"]) });
  return <div className="page-enter max-w-4xl"><PageHeader eyebrow="Make it yours" title="Settings" description="Your account and the way you like to work." />
    <div className="grid items-start gap-6 xl:grid-cols-[1.25fr_1fr]"><Card className="p-6">
      <div className="mb-6 flex items-center gap-3"><span className="flex size-11 items-center justify-center rounded-full bg-primary/10 text-sm font-semibold text-primary">{initials(user?.name || "")}</span><div><h2 className="text-sm font-semibold">Personal details</h2><p className="mt-1 text-xs text-muted-foreground">Keep your profile up to date.</p></div></div>
      <form noValidate className="space-y-5" onSubmit={form.handleSubmit(values => mutation.mutate(values))}>
        <Field id="profile-name" label="Full name" error={form.formState.errors.name?.message}><Input id="profile-name" autoComplete="name" {...form.register("name")} /></Field>
        <Field id="profile-email" label="Email address" error={form.formState.errors.email?.message}><Input id="profile-email" type="email" autoComplete="username" {...form.register("email")} /></Field>
        <Field id="profile-password" label="Current password" error={form.formState.errors.currentPassword?.message} hint="Confirm it's you before saving account changes."><PasswordInput id="profile-password" autoComplete="current-password" {...form.register("currentPassword")} /></Field>
        <FormError message={form.formState.errors.root?.message} /><Button type="submit" disabled={mutation.isPending}>{mutation.isPending ? <LoaderCircle className="animate-spin" /> : <UserRound />}Save changes</Button>
      </form>
    </Card><div className="space-y-6"><Card className="p-6"><h2 className="text-sm font-semibold">Appearance</h2><p className="mb-5 mt-1 text-xs text-muted-foreground">A comfortable view, day or night.</p>
      <div className="grid grid-cols-3 gap-2">{([{ value: "light", label: "Light", Icon: Sun }, { value: "dark", label: "Dark", Icon: Moon }, { value: "system", label: "System", Icon: Laptop }] as const).map(({ value, label, Icon }) =>
        <Button key={value} variant={theme === value ? "secondary" : "outline"} aria-pressed={theme === value} className="h-20! flex-col! gap-2!" onClick={() => { if(user)void api.preferences({theme:value.toUpperCase() as "LIGHT"|"DARK"|"SYSTEM",defaultCurrency:"MYR",currencyDisplay:user.currencyDisplay}).then(updated=>{updateUser(updated);setTheme(value);}).catch(error=>toast.error(error.message)); }}><Icon />{label}</Button>)}</div>
    </Card><Card className="p-6"><h2 className="flex items-center gap-2 text-sm font-semibold"><ShieldCheck className="size-4 text-primary" />Your workspace</h2><p className="mt-3 text-xs leading-6 text-muted-foreground">Your transactions, categories, and budgets belong to your personal account. Amounts are shown in Malaysian Ringgit (MYR).</p><div className="my-4 h-px bg-border" /><Button variant="outline" className="w-full" disabled={signingOut} onClick={() => {
      setSigningOut(true); void logout().catch(error => { toast.error(error.message); setSigningOut(false); });
    }}><LogOut />{signingOut ? "Signing out..." : "Sign out"}</Button></Card></div></div>
    <SecurityPreferences />
  </div>;
}
