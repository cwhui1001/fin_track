// Modern Intl formats decimal strings without a floating-point conversion; the cast is types-only.
export function money(value: number | string, currencyDisplay: "symbol" | "code" = "symbol") {
  return new Intl.NumberFormat("en-MY", { style: "currency", currency: "MYR", currencyDisplay, minimumFractionDigits: 2 }).format(value as number);
}
export function compactMoney(value: number) {
  return new Intl.NumberFormat("en-MY", { notation: "compact", maximumFractionDigits: 1 }).format(value);
}
export function today() {
  const date = new Date();
  return [date.getFullYear(), String(date.getMonth() + 1).padStart(2, "0"), String(date.getDate()).padStart(2, "0")].join("-");
}
export function currentPeriod() { return today().slice(0, 7); }
export function periodParts(period: string) { return { year: Number(period.slice(0, 4)), month: Number(period.slice(5, 7)) }; }
export function monthName(period: string) {
  return new Intl.DateTimeFormat("en-MY", { month: "long", year: "numeric" }).format(new Date(period + "-01T12:00:00"));
}
export function dateLabel(date: string) {
  return new Intl.DateTimeFormat("en-MY", { day: "numeric", month: "short", year: "numeric" }).format(new Date(date + "T12:00:00"));
}
export function initials(name: string) { return name.split(/\s+/).filter(Boolean).slice(0, 2).map(value => value[0]).join("").toUpperCase(); }
export function safeRedirect(path: string | null) {
  return ["/dashboard", "/transactions", "/categories", "/budgets", "/savings", "/analytics", "/settings"].includes(path || "") ? path! : "/dashboard";
}

export function percentage(value: number | string) {
  return new Intl.NumberFormat("en-MY", { maximumFractionDigits: 2 }).format(value as number) + "%";
}
