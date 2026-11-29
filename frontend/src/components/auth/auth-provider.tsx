"use client";
import { createContext, useContext, useEffect, type ReactNode } from "react";
import { useQuery, useQueryClient } from "@tanstack/react-query";
import { useRouter } from "next/navigation";
import { useTheme } from "next-themes";
import { MoneyDisplayContext } from "@/components/common/money-preferences";
import { api, onUnauthorized, resetCsrf } from "@/lib/api";
import type { User } from "@/lib/contracts";
import type { LoginValues } from "@/lib/validation";

interface AuthState {
  user: User | null; loading: boolean; error: Error | null;
  retry: () => void; login: (values: LoginValues) => Promise<User>; logout: () => Promise<void>;
  updateUser: (user: User) => void;
}
const AuthContext = createContext<AuthState | null>(null);
export const authKey = ["auth", "me"] as const;
export function AuthProvider({ children }: { children: ReactNode }) {
  const client = useQueryClient();
  const { setTheme } = useTheme();
  const router = useRouter();
  const auth = useQuery({ queryKey: authKey, queryFn: ({ signal }) => api.me(signal), retry: false });
  useEffect(() => { if (auth.data) setTheme(auth.data.theme.toLowerCase()); }, [auth.data?.id, auth.data?.theme, auth.data, setTheme]);
  useEffect(() => onUnauthorized(() => {
    resetCsrf();
    void client.cancelQueries();
    client.clear();
    client.setQueryData(authKey, null);
    router.replace("/login?expired=1");
  }), [client, router]);
  const value: AuthState = {
    user: auth.data || null, loading: auth.isPending, error: auth.error,
    retry: () => { void auth.refetch(); },
    login: async values => {
      await client.cancelQueries();
      const user = await api.login(values);
      client.clear(); client.setQueryData(authKey, user);
      return user;
    },
    logout: async () => {
      await api.logout();
      await client.cancelQueries();
      client.clear(); client.setQueryData(authKey, null);
      router.replace("/login");
    },
    updateUser: user => client.setQueryData(authKey, user),
  };
  return <AuthContext.Provider value={value}><MoneyDisplayContext.Provider value={auth.data?.currencyDisplay || "SYMBOL"}>{children}</MoneyDisplayContext.Provider></AuthContext.Provider>;
}
export function useAuth() {
  const auth = useContext(AuthContext);
  if (!auth) throw new Error("useAuth must be used inside AuthProvider");
  return auth;
}
