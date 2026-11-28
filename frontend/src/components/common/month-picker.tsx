import { CalendarDays } from "lucide-react";
export function MonthPicker({ value, onChange }: { value: string; onChange: (value: string) => void }) {
  return <div className="flex h-10 items-center gap-2 rounded-lg border bg-card px-3">
    <CalendarDays className="size-4 shrink-0 text-muted-foreground" /><label className="sr-only" htmlFor="selected-month">Selected month</label>
    <input id="selected-month" aria-label="Selected month" type="month" min="1000-01" max="9999-12"
      value={value} onChange={event => { if (/^[1-9]\d{3}-(0[1-9]|1[0-2])$/.test(event.target.value)) onChange(event.target.value); }}
      className="w-36 bg-transparent text-xs font-medium outline-none" />
  </div>;
}
