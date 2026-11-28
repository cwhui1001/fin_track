import type { FieldPath, FieldValues, UseFormSetError } from "react-hook-form";
import { ApiError } from "@/lib/api";
export function Field({ id, label, error, hint, children }: {
  id: string; label: string; error?: string; hint?: string; children: React.ReactNode;
}) {
  return <div className="field"><label htmlFor={id}>{label}</label>{children}
    {error ? <p id={id + "-error"} role="alert" className="field-error">{error}</p>
      : hint ? <p className="text-[11px] leading-relaxed text-muted-foreground">{hint}</p> : null}
  </div>;
}
export function applyFormError<T extends FieldValues>(error: unknown, setError: UseFormSetError<T>, fields: string[]) {
  if (error instanceof ApiError) {
    for (const [key, message] of Object.entries(error.fields)) {
      const mapped = key === "dateSupported" ? "transactionDate"
        : key === "passwordWithinByteLimit" ? (fields.includes("currentPassword") ? "currentPassword" : "password") : key;
      if (fields.includes(mapped)) setError(mapped as FieldPath<T>, { type: "server", message });
    }
  }
  setError("root", { message: error instanceof Error ? error.message : "Please try again." });
}
