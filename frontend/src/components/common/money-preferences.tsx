"use client";
import { createContext, useContext } from "react";
import { money } from "@/lib/format";
export const MoneyDisplayContext = createContext<"SYMBOL" | "CODE">("SYMBOL");
export function useMoney() {
 const display = useContext(MoneyDisplayContext);
 return (value: number | string) => money(value, display === "CODE" ? "code" : "symbol");
}
