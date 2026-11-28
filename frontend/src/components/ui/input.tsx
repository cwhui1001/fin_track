import * as React from "react";
import { cn } from "@/lib/utils";
export const Input = React.forwardRef<HTMLInputElement, React.ComponentProps<"input">>(
  ({ className, type, ...props }, ref) => <input ref={ref} type={type} data-slot="input"
    className={cn("h-11 w-full min-w-0 rounded-lg border bg-card px-3 text-sm transition-shadow placeholder:text-muted-foreground/65 focus:border-primary focus:outline-none focus:ring-3 focus:ring-primary/10 aria-invalid:border-destructive disabled:opacity-50", className)} {...props} />);
Input.displayName = "Input";
