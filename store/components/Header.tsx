"use client";

import Link from "next/link";
import { usePathname } from "next/navigation";
import { useEffect, useState } from "react";
import { Menu, Search, ShoppingBag, User, X } from "lucide-react";
import { useCart } from "@/lib/cart";
import { BRAND } from "@/lib/brand";
import { CATEGORIES } from "@/lib/products";

export function Header() {
  const { count, setOpen } = useCart();
  const [menu, setMenu] = useState(false);
  const pathname = usePathname();
  useEffect(() => setMenu(false), [pathname]);

  return (
    <header className="sticky top-0 z-40 border-b border-line bg-ivory/90 backdrop-blur">
      <div className="bg-ink py-2 text-center text-[11px] uppercase tracking-[0.18em] text-ivory">
        Free shipping above ₹{BRAND.freeShippingOver.toLocaleString("en-IN")} · Easy 15-day returns
      </div>
      <div className="mx-auto grid h-16 max-w-[1440px] grid-cols-[1fr_auto_1fr] items-center px-4 md:h-20 md:px-10">
        <nav className="flex items-center gap-7">
          <button className="md:hidden" aria-label="Open menu" onClick={() => setMenu(true)}>
            <Menu size={22} strokeWidth={1.5} />
          </button>
          <Link href="/shop" className="caps hidden hover:text-accent md:inline">Shop all</Link>
          {CATEGORIES.slice(0, 3).map((c) => (
            <Link key={c.id} href={`/shop?category=${c.id}`} className="caps hidden hover:text-accent lg:inline">{c.label}</Link>
          ))}
        </nav>
        <Link href="/" className="font-serif text-2xl tracking-[0.08em] md:text-[28px]">{BRAND.name}</Link>
        <div className="flex items-center justify-end gap-5">
          <Link href="/shop" aria-label="Search" className="hidden sm:block"><Search size={20} strokeWidth={1.5} /></Link>
          <button aria-label="Account" className="hidden sm:block"><User size={20} strokeWidth={1.5} /></button>
          <button aria-label={`Cart, ${count} items`} onClick={() => setOpen(true)} className="relative">
            <ShoppingBag size={20} strokeWidth={1.5} />
            {count > 0 && (
              <span className="absolute -right-2 -top-2 flex h-4 min-w-4 items-center justify-center rounded-full bg-ink px-1 text-[10px] text-ivory">{count}</span>
            )}
          </button>
        </div>
      </div>

      {menu && (
        <div className="fixed inset-0 z-50 bg-ivory md:hidden">
          <div className="flex h-16 items-center justify-between border-b border-line px-4">
            <span className="font-serif text-2xl tracking-[0.08em]">{BRAND.name}</span>
            <button aria-label="Close menu" onClick={() => setMenu(false)}><X size={22} strokeWidth={1.5} /></button>
          </div>
          <nav className="flex flex-col px-4 py-6">
            <Link href="/shop" className="border-b border-line py-5 font-serif text-3xl">Shop all</Link>
            {CATEGORIES.map((c) => (
              <Link key={c.id} href={`/shop?category=${c.id}`} className="border-b border-line py-5 font-serif text-3xl">{c.label}</Link>
            ))}
            <Link href="/cart" className="caps mt-8">Bag ({count})</Link>
          </nav>
        </div>
      )}
    </header>
  );
}
