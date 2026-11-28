"use client";
import Link from "next/link";
import { useRouter, useSearchParams } from "next/navigation";
import { useForm } from "react-hook-form";
import { zodResolver } from "@hookform/resolvers/zod";
import { ArrowRight, CheckCircle2, LoaderCircle, ShieldCheck } from "lucide-react";
import { useAuth } from "@/components/auth/auth-provider";
import { api } from "@/lib/api";
import { loginSchema, registerSchema, type LoginValues, type RegisterValues } from "@/lib/validation";
import { safeRedirect } from "@/lib/format";
import { Field, applyFormError } from "@/components/common/form-field";
import { PasswordInput } from "@/components/common/password-input";
import { FormError } from "@/components/common/states";
import { Button } from "@/components/ui/button";
import { Input } from "@/components/ui/input";

export function LoginForm() {
  const auth = useAuth(); const router = useRouter(); const params = useSearchParams();
  const form = useForm<LoginValues>({ resolver: zodResolver(loginSchema), defaultValues: { email: "", password: "" } });
  const submit = form.handleSubmit(async values => {
    try { await auth.login(values); form.reset(); router.replace(safeRedirect(params.get("next"))); }
    catch (error) { applyFormError(error, form.setError, ["email", "password"]); }
  });
  return <><p className="mb-2 text-[10px] font-semibold uppercase tracking-[.16em] text-primary">Welcome to your workspace</p>
    <h1 className="text-[32px] font-semibold tracking-[-.04em]">Welcome back.</h1><p className="mb-8 mt-2 text-sm text-muted-foreground">Sign in and pick up where you left off.</p>
    {params.get("registered") && <div role="status" className="mb-5 flex gap-2 rounded-lg bg-primary/10 p-3 text-xs text-primary"><CheckCircle2 className="size-4 shrink-0" />Your account is ready. Sign in to get started.</div>}
    {params.get("expired") && <p role="status" className="mb-5 rounded-lg bg-muted p-3 text-xs text-muted-foreground">Your session ended. Please sign in again.</p>}
    <form onSubmit={submit} noValidate className="space-y-5">
      <Field id="email" label="Email address" error={form.formState.errors.email?.message}><Input id="email" type="email" autoComplete="username" placeholder="you@example.com" aria-invalid={!!form.formState.errors.email} {...form.register("email")} /></Field>
      <Field id="password" label="Password" error={form.formState.errors.password?.message}><PasswordInput id="password" autoComplete="current-password" aria-invalid={!!form.formState.errors.password} {...form.register("password")} /></Field>
      <FormError message={form.formState.errors.root?.message} />
      <Button type="submit" size="lg" disabled={form.formState.isSubmitting} className="w-full">{form.formState.isSubmitting ? <LoaderCircle className="animate-spin" /> : null}Sign in<ArrowRight className="ml-auto" /></Button>
    </form>
    <p className="mt-7 text-center text-xs text-muted-foreground">New to FinTrack? <Link href="/register" className="ml-1 font-semibold text-primary hover:underline">Create an account</Link></p>
    <div className="mt-8 flex justify-center gap-1.5 text-[10px] text-muted-foreground"><ShieldCheck className="size-3.5" />A private space for your finances.</div>
  </>;
}
export function RegisterForm() {
  const router = useRouter();
  const form = useForm<RegisterValues>({ resolver: zodResolver(registerSchema), defaultValues: { name: "", email: "", password: "", confirmPassword: "" } });
  const submit = form.handleSubmit(async ({ name, email, password }) => {
    try { await api.register({ name, email, password }); form.reset(); router.replace("/login?registered=1"); }
    catch (error) { applyFormError(error, form.setError, ["name", "email", "password"]); }
  });
  return <><p className="mb-2 text-[10px] font-semibold uppercase tracking-[.16em] text-primary">A fresh start</p>
    <h1 className="text-[32px] font-semibold tracking-[-.04em]">Your money. Your way.</h1><p className="mb-7 mt-2 text-sm text-muted-foreground">Create a free personal workspace.</p>
    <form onSubmit={submit} noValidate className="space-y-4">
      <Field id="name" label="Full name" error={form.formState.errors.name?.message}><Input id="name" autoComplete="name" placeholder="Your name" {...form.register("name")} /></Field>
      <Field id="email" label="Email address" error={form.formState.errors.email?.message}><Input id="email" type="email" autoComplete="username" placeholder="you@example.com" {...form.register("email")} /></Field>
      <Field id="password" label="Password" error={form.formState.errors.password?.message} hint="12+ characters with uppercase, lowercase, a number, and a symbol."><PasswordInput id="password" autoComplete="new-password" {...form.register("password")} /></Field>
      <Field id="confirmPassword" label="Confirm password" error={form.formState.errors.confirmPassword?.message}><PasswordInput id="confirmPassword" autoComplete="new-password" {...form.register("confirmPassword")} /></Field>
      <FormError message={form.formState.errors.root?.message} />
      <Button type="submit" size="lg" disabled={form.formState.isSubmitting} className="w-full">{form.formState.isSubmitting && <LoaderCircle className="animate-spin" />}Create account<ArrowRight className="ml-auto" /></Button>
    </form>
    <p className="mt-6 text-center text-xs text-muted-foreground">Already have an account? <Link href="/login" className="ml-1 font-semibold text-primary hover:underline">Sign in</Link></p>
  </>;
}
