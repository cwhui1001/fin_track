"use client";
import { useForm } from "react-hook-form";
import { zodResolver } from "@hookform/resolvers/zod";
import { useMutation, useQueryClient } from "@tanstack/react-query";
import { useRouter } from "next/navigation";
import { useTheme } from "next-themes";
import { toast } from "sonner";
import { api } from "@/lib/api";
import type { PreferencesInput } from "@/lib/contracts";
import { passwordChangeSchema, type PasswordChangeValues } from "@/lib/validation";
import { useAuth, authKey } from "@/components/auth/auth-provider";
import { Field, applyFormError } from "@/components/common/form-field";
import { PasswordInput } from "@/components/common/password-input";
import { FormError } from "@/components/common/states";
import { Button } from "@/components/ui/button";
import { Card } from "@/components/ui/card";
export function SecurityPreferences() {
 const { user, updateUser } = useAuth(); const client = useQueryClient(); const router = useRouter(); const { setTheme } = useTheme();
 const preferences = useMutation({ mutationFn: (body: PreferencesInput) => api.preferences(body), onSuccess: updated => { updateUser(updated);setTheme(updated.theme.toLowerCase());toast.success("Preferences saved"); }, onError: error => toast.error(error.message) });
 const form = useForm<PasswordChangeValues>({ resolver: zodResolver(passwordChangeSchema), defaultValues:{currentPassword:"",newPassword:"",confirmPassword:""} });
 const password = useMutation({ mutationFn: (values: PasswordChangeValues) => api.changePassword({currentPassword:values.currentPassword,newPassword:values.newPassword}), onSuccess: async () => {
  form.reset(); await client.cancelQueries();client.clear();client.setQueryData(authKey,null);router.replace("/login?passwordChanged=1");toast.success("Password changed. Sign in again.");
 }, onError: error => applyFormError(error,form.setError,["currentPassword","newPassword"]) });
 return <div className="mt-6 grid items-start gap-6 xl:grid-cols-2"><Card className="p-6"><h2 className="mb-3 text-sm font-semibold">Saved preferences</h2><p className="mb-4 text-xs leading-6 text-muted-foreground">Theme and currency display are saved to your account. All amounts are MYR; changing the display does not convert money.</p>
 <Field id="saved-theme" label="Default theme"><select id="saved-theme" className="select w-full" disabled={preferences.isPending} value={user?.theme || "SYSTEM"} onChange={event => { if(user)preferences.mutate({theme:event.target.value as PreferencesInput["theme"],defaultCurrency:"MYR",currencyDisplay:user.currencyDisplay}); }}><option value="SYSTEM">System</option><option value="LIGHT">Light</option><option value="DARK">Dark</option></select></Field>
 <div className="mt-4"><Field id="currency-display" label="Currency display"><select id="currency-display" className="select w-full" disabled={preferences.isPending} value={user?.currencyDisplay || "SYMBOL"} onChange={event => { if(user)preferences.mutate({theme:user.theme,defaultCurrency:"MYR",currencyDisplay:event.target.value as PreferencesInput["currencyDisplay"]}); }}><option value="SYMBOL">MYR - symbol (RM)</option><option value="CODE">MYR - currency code (MYR)</option></select></Field></div>
 </Card><Card className="p-6"><h2 className="text-sm font-semibold">Change password</h2><p className="mb-5 mt-2 text-xs text-muted-foreground">Confirm your current password. Changing it signs out all sessions.</p>
 <form noValidate className="space-y-4" onSubmit={form.handleSubmit(values => password.mutate(values))}>
 <Field id="change-current" label="Current account password" error={form.formState.errors.currentPassword?.message}><PasswordInput id="change-current" autoComplete="current-password" {...form.register("currentPassword")} /></Field>
 <Field id="change-new" label="New password" error={form.formState.errors.newPassword?.message}><PasswordInput id="change-new" autoComplete="new-password" {...form.register("newPassword")} /></Field>
 <Field id="change-confirm" label="Confirm new password" error={form.formState.errors.confirmPassword?.message}><PasswordInput id="change-confirm" autoComplete="new-password" {...form.register("confirmPassword")} /></Field>
 <FormError message={form.formState.errors.root?.message} /><Button disabled={password.isPending}>{password.isPending ? "Updating..." : "Change password"}</Button></form>
 </Card></div>;
}
