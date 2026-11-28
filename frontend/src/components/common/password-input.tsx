"use client";
import * as React from "react";
import { Eye, EyeOff } from "lucide-react";
import { Input } from "@/components/ui/input";
export const PasswordInput = React.forwardRef<HTMLInputElement, React.ComponentProps<typeof Input>>((props, ref) => {
  const [visible, setVisible] = React.useState(false);
  return <div className="relative"><Input ref={ref} {...props} type={visible ? "text" : "password"} className="pr-11" />
    <button type="button" aria-label={visible ? "Hide password" : "Show password"} aria-pressed={visible}
      className="absolute inset-y-0 right-0 flex w-11 items-center justify-center text-muted-foreground hover:text-foreground"
      onClick={() => setVisible(!visible)}>{visible ? <EyeOff className="size-4" /> : <Eye className="size-4" />}</button>
  </div>;
});
PasswordInput.displayName = "PasswordInput";
