"use client";

import { createContext, useCallback, useContext, useEffect, useMemo, useState } from "react";
import type { Product } from "./products";

// Products can be added/deleted by the admin, so each cart line keeps a small copy of what it needs to display.
export type CartProduct = Pick<Product, "slug" | "name" | "price" | "image" | "tone" | "colors">;
export type CartLine = { slug: string; size: string; color: string; qty: number; product: CartProduct };

export const snapshot = (p: Product): CartProduct => ({ slug: p.slug, name: p.name, price: p.price, image: p.image, tone: p.tone, colors: p.colors });

type Ctx = {
  lines: CartLine[];
  count: number;
  subtotal: number;
  open: boolean;
  setOpen: (v: boolean) => void;
  add: (line: CartLine) => void;
  update: (i: number, qty: number) => void;
  remove: (i: number) => void;
  clear: () => void;
};

const CartContext = createContext<Ctx | null>(null);
const KEY = "abbfashion-cart-v1";

export function CartProvider({ children }: { children: React.ReactNode }) {
  const [lines, setLines] = useState<CartLine[]>([]);
  const [open, setOpen] = useState(false);
  const [loaded, setLoaded] = useState(false);

  useEffect(() => {
    try {
      const s = localStorage.getItem(KEY);
      const parsed = s ? JSON.parse(s) : [];
      if (Array.isArray(parsed)) setLines(parsed.filter((l) => l?.product?.name && typeof l.product.price === "number"));
    } catch {}
    setLoaded(true);
  }, []);

  useEffect(() => {
    if (!loaded) return;
    try {
      localStorage.setItem(KEY, JSON.stringify(lines));
    } catch {}
  }, [lines, loaded]);

  const add = useCallback((line: CartLine) => {
    setLines((prev) => {
      const i = prev.findIndex((l) => l.slug === line.slug && l.size === line.size && l.color === line.color);
      if (i === -1) return [...prev, line];
      const next = [...prev];
      next[i] = { ...next[i], product: line.product, qty: Math.min(10, next[i].qty + line.qty) };
      return next;
    });
    setOpen(true);
  }, []);

  const update = useCallback((i: number, qty: number) => {
    setLines((prev) => (qty <= 0 ? prev.filter((_, j) => j !== i) : prev.map((l, j) => (j === i ? { ...l, qty: Math.min(10, qty) } : l))));
  }, []);
  const remove = useCallback((i: number) => setLines((prev) => prev.filter((_, j) => j !== i)), []);
  const clear = useCallback(() => setLines([]), []);

  const value = useMemo(
    () => ({
      lines,
      count: lines.reduce((a, l) => a + l.qty, 0),
      subtotal: lines.reduce((a, l) => a + l.qty * l.product.price, 0),
      open, setOpen, add, update, remove, clear,
    }),
    [lines, open, add, update, remove, clear],
  );

  return <CartContext.Provider value={value}>{children}</CartContext.Provider>;
}

export function useCart() {
  const c = useContext(CartContext);
  if (!c) throw new Error("useCart must be used inside CartProvider");
  return c;
}
