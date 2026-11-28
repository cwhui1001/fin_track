import type { Metadata } from "next";
import { Providers } from "@/components/providers";
import "./globals.css";

export const metadata: Metadata = { title: { default: "FinTrack", template: "%s | FinTrack" }, description: "Your money, with a little more clarity. Personal finance tracking, budgets, and insights." };
export default function RootLayout({ children }: Readonly<{ children: React.ReactNode }>) {
  return <html lang="en" suppressHydrationWarning><body className="antialiased"><Providers>{children}</Providers></body></html>;
}
