"use client";

import Link from "next/link";
import { useEffect } from "react";
import { X } from "lucide-react";
import { useCart } from "@/lib/cart";
import { formatPrice } from "@/lib/products";
import { BRAND } from "@/lib/brand";
import { ProductImage } from "./ProductImage";
import { QtyStepper } from "./QtyStepper";

export function CartDrawer() {
  const { open, setOpen, lines, subtotal, update, remove } = useCart();
  const remaining = Math.max(0, BRAND.freeShippingOver - subtotal);

  useEffect(() => {
    if (!open) return;
    const onKey = (e: KeyboardEvent) => e.key === "Escape" && setOpen(false);
    document.addEventListener("keydown", onKey);
    document.body.style.overflow = "hidden";
    return () => { document.removeEventListener("keydown", onKey); document.body.style.overflow = ""; };
  }, [open, setOpen]);

  return (
    <div className={`fixed inset-0 z-50 ${open ? "" : "pointer-events-none"}`} aria-hidden={!open}>
      <div onClick={() => setOpen(false)} className={`absolute inset-0 bg-ink/40 transition-opacity duration-300 ${open ? "opacity-100" : "opacity-0"}`} />
      <aside role="dialog" aria-label="Shopping bag"
        className={`absolute right-0 top-0 flex h-full w-full max-w-md flex-col bg-ivory transition-transform duration-300 ${open ? "translate-x-0" : "translate-x-full"}`}>
        <div className="flex items-center justify-between border-b border-line px-6 py-5">
          <h2 className="font-serif text-2xl">Your bag</h2>
          <button aria-label="Close bag" onClick={() => setOpen(false)}><X size={22} strokeWidth={1.5} /></button>
        </div>

        {lines.length === 0 ? (
          <div className="flex flex-1 flex-col items-center justify-center gap-6 px-6 text-center">
            <p className="font-serif text-2xl">Your bag is empty</p>
            <Link href="/shop" onClick={() => setOpen(false)} className="btn btn-dark">Continue shopping</Link>
          </div>
        ) : (
          <>
            <div className="border-b border-line px-6 py-4 text-sm">
              {remaining > 0 ? <>You are <b>{formatPrice(remaining)}</b> away from free shipping</> : <>You have unlocked <b>free shipping</b></>}
              <div className="mt-2 h-[2px] bg-line"><div className="h-full bg-ink transition-all" style={{ width: `${Math.min(100, (subtotal / BRAND.freeShippingOver) * 100)}%` }} /></div>
            </div>
            <ul className="flex-1 divide-y divide-line overflow-y-auto px-6">
              {lines.map((l, i) => (
                <li key={`${l.slug}-${l.size}-${l.color}`} className="flex gap-4 py-5">
                  <ProductImage product={l.product} className="aspect-[3/4] w-24 shrink-0" />
                  <div className="flex flex-1 flex-col">
                    <div className="flex justify-between gap-2 text-[15px]"><span>{l.product.name}</span><span>{formatPrice(l.product.price * l.qty)}</span></div>
                    <div className="mt-1 text-xs text-stone">{l.color} · {l.size}</div>
                    <div className="mt-auto flex items-center justify-between">
                      <QtyStepper value={l.qty} onChange={(n) => update(i, n)} />
                      <button onClick={() => remove(i)} className="text-xs text-stone underline underline-offset-4">Remove</button>
                    </div>
                  </div>
                </li>
              ))}
            </ul>
            <div className="border-t border-line px-6 py-6">
              <div className="flex justify-between text-[15px]"><span>Subtotal</span><span>{formatPrice(subtotal)}</span></div>
              <p className="mt-1 text-xs text-stone">Shipping and taxes calculated at checkout.</p>
              <Link href="/checkout" onClick={() => setOpen(false)} className="btn btn-dark mt-5 w-full">Checkout</Link>
              <Link href="/cart" onClick={() => setOpen(false)} className="caps mt-4 block text-center underline underline-offset-4">View bag</Link>
            </div>
          </>
        )}
      </aside>
    </div>
  );
}
