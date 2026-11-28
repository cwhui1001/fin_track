import { ChevronLeft, ChevronRight } from "lucide-react";
import { Button } from "@/components/ui/button";
export function Pagination({ page, size, total, pages, onChange, pending }: {
  page: number; size: number; total: number; pages: number; onChange: (page: number) => void; pending?: boolean;
}) {
  return <div className="flex flex-wrap items-center justify-between gap-3 border-t px-5 py-4">
    <p className="text-xs text-muted-foreground">{total ? <>Showing <span className="font-medium text-foreground">{page * size + 1}–{Math.min((page + 1) * size, total)}</span> of {total}</> : "No records"}</p>
    <div className="flex items-center gap-2"><span className="mr-2 text-xs text-muted-foreground">Page {page + 1} of {Math.max(1, pages)}</span>
      <Button size="icon" variant="outline" aria-label="Previous page" disabled={page === 0 || pending} onClick={() => onChange(page - 1)}><ChevronLeft /></Button>
      <Button size="icon" variant="outline" aria-label="Next page" disabled={page + 1 >= pages || pending} onClick={() => onChange(page + 1)}><ChevronRight /></Button>
    </div>
  </div>;
}
