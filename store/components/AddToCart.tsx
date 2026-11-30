"use client";

import { useState } from "react";
import { Check } from "lucide-react";
import { snapshot, useCart } from "@/lib/cart";
import type { Product } from "@/lib/products";
import { BRAND } from "@/lib/brand";

export function AddToCart({ product }: { product: Product }) {
  const { add } = useCart();
  const [color, setColor] = useState(product.colors[0].name);
  const [size, setSize] = useState<string | null>(null);
  const [error, setError] = useState(false);

  return (
    <div className="mt-8">
      <div className="caps">Colour: <span className="normal-case tracking-normal text-stone">{color}</span></div>
      <div className="mt-3 flex gap-3">
        {product.colors.map((c) => (
          <button key={c.name} aria-label={c.name} aria-pressed={color === c.name} onClick={() => setColor(c.name)}
            className={`h-9 w-9 rounded-full p-[3px] ring-1 ${color === c.name ? "ring-ink" : "ring-transparent hover:ring-line"}`}>
            <span className="block h-full w-full rounded-full border border-line" style={{ background: c.hex }} />
          </button>
        ))}
      </div>

      <div className="mt-8 flex items-center justify-between">
        <span className="caps">Size</span>
        <button className="text-xs text-stone underline underline-offset-4">Size guide</button>
      </div>
      <div className="mt-3 grid grid-cols-5 gap-2">
        {product.sizes.map((s) => (
          <button key={s} aria-pressed={size === s} onClick={() => { setSize(s); setError(false); }}
            className={`h-12 border text-sm transition-colors ${size === s ? "border-ink bg-ink text-ivory" : "border-line bg-white hover:border-ink"}`}>
            {s}
          </button>
        ))}
      </div>
      {error && <p role="alert" className="mt-2 text-sm text-sale">Please select a size.</p>}

      <button
        className="btn btn-dark mt-6 w-full"
        onClick={() => { if (!size) { setError(true); return; } add({ slug: product.slug, size, color, qty: 1, product: snapshot(product) }); }}
      >
        Add to bag
      </button>
      <ul className="mt-5 space-y-2 text-sm text-stone">
        <li className="flex items-center gap-2"><Check size={14} /> Free shipping above ₹{BRAND.freeShippingOver.toLocaleString("en-IN")}</li>
        <li className="flex items-center gap-2"><Check size={14} /> Cash on delivery available</li>
      </ul>
    </div>
  );
}
