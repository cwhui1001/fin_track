import * as React from "react";
import { Slot } from "@radix-ui/react-slot";
import { cva, type VariantProps } from "class-variance-authority";
import { cn } from "@/lib/utils";

export const buttonVariants = cva("inline-flex items-center justify-center gap-2 whitespace-nowrap rounded-lg text-[13px] font-semibold transition-colors disabled:pointer-events-none disabled:opacity-50 [&_svg]:size-4 outline-none focus-visible:ring-2 focus-visible:ring-primary/40", {
  variants: {
    variant: {
      default: "bg-primary text-primary-foreground hover:bg-primary/90 shadow-xs",
      outline: "border bg-card hover:bg-muted",
      ghost: "hover:bg-muted text-muted-foreground hover:text-foreground",
      destructive: "bg-destructive text-white hover:bg-destructive/90",
      secondary: "bg-muted text-foreground hover:bg-muted/70",
    },
    size: { default: "h-10 px-4", sm: "h-8 px-3 text-xs", icon: "size-9", lg: "h-11 px-5" },
  },
  defaultVariants: { variant: "default", size: "default" },
});
export function Button({ className, variant, size, asChild = false, ...props }:
  React.ButtonHTMLAttributes<HTMLButtonElement> & VariantProps<typeof buttonVariants> & { asChild?: boolean }) {
  const Component = asChild ? Slot : "button";
  return <Component data-slot="button" className={cn(buttonVariants({ variant, size }), className)} {...props} />;
}
