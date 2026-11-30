import { Minus, Plus } from "lucide-react";

export function QtyStepper({ value, onChange }: { value: number; onChange: (n: number) => void }) {
  return (
    <div className="inline-flex h-9 items-center border border-line">
      <button aria-label="Decrease quantity" className="flex h-full w-9 items-center justify-center" onClick={() => onChange(value - 1)}><Minus size={14} /></button>
      <span className="w-6 text-center text-sm" aria-live="polite">{value}</span>
      <button aria-label="Increase quantity" className="flex h-full w-9 items-center justify-center" onClick={() => onChange(value + 1)} disabled={value >= 10}><Plus size={14} /></button>
    </div>
  );
}
