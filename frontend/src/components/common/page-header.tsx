export function PageHeader({ eyebrow, title, description, action }: {
  eyebrow?: string; title: string; description: string; action?: React.ReactNode;
}) {
  return <div className="mb-7 flex flex-wrap items-end justify-between gap-4">
    <div>{eyebrow && <p className="mb-2 text-[10px] font-semibold uppercase tracking-[.16em] text-primary">{eyebrow}</p>}
      <h1 className="text-[28px] font-semibold leading-tight tracking-[-.04em] sm:text-[32px]">{title}</h1>
      <p className="mt-2 text-[13px] leading-relaxed text-muted-foreground">{description}</p></div>{action}
  </div>;
}
