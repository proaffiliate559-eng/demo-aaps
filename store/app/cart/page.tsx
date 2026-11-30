"use client";

import Link from "next/link";
import { useCart } from "@/lib/cart";
import { formatPrice } from "@/lib/products";
import { totals } from "@/lib/totals";
import { ProductImage } from "@/components/ProductImage";
import { QtyStepper } from "@/components/QtyStepper";

export default function CartPage() {
  const { lines, subtotal, update, remove } = useCart();
  const { shipping, total } = totals(subtotal);

  if (lines.length === 0) {
    return (
      <div className="mx-auto flex max-w-xl flex-col items-center px-4 py-32 text-center">
        <h1 className="font-serif text-5xl">Your bag is empty</h1>
        <p className="mt-4 text-stone">Discover pieces made to be worn for years.</p>
        <Link href="/shop" className="btn btn-dark mt-10">Shop the collection</Link>
      </div>
    );
  }

  return (
    <div className="mx-auto max-w-[1440px] px-4 py-12 md:px-10 md:py-16">
      <h1 className="font-serif text-5xl font-light md:text-6xl">Your bag</h1>
      <div className="mt-10 grid gap-12 lg:grid-cols-[1fr_400px]">
        <ul className="divide-y divide-line border-y border-line">
          {lines.map((l, i) => (
            <li key={`${l.slug}-${l.size}-${l.color}`} className="flex gap-5 py-6">
              <Link href={`/product/${l.slug}`}><ProductImage product={l.product} className="aspect-[3/4] w-28 md:w-36" /></Link>
              <div className="flex flex-1 flex-col">
                <div className="flex justify-between gap-4">
                  <div>
                    <Link href={`/product/${l.slug}`} className="text-lg">{l.product.name}</Link>
                    <p className="mt-1 text-sm text-stone">Colour: {l.color} · Size: {l.size}</p>
                    <p className="mt-1 text-sm text-stone">{formatPrice(l.product.price)} each</p>
                  </div>
                  <span className="text-lg">{formatPrice(l.product.price * l.qty)}</span>
                </div>
                <div className="mt-auto flex items-center gap-6 pt-4">
                  <QtyStepper value={l.qty} onChange={(n) => update(i, n)} />
                  <button onClick={() => remove(i)} className="text-sm text-stone underline underline-offset-4">Remove</button>
                </div>
              </div>
            </li>
          ))}
        </ul>
        <aside className="h-fit bg-sand p-8">
          <h2 className="font-serif text-3xl">Order summary</h2>
          <dl className="mt-6 space-y-3 text-[15px]">
            <div className="flex justify-between"><dt>Subtotal</dt><dd>{formatPrice(subtotal)}</dd></div>
            <div className="flex justify-between"><dt>Shipping</dt><dd>{shipping ? formatPrice(shipping) : "Free"}</dd></div>
            <div className="flex justify-between border-t border-ink/15 pt-4 text-lg"><dt>Total</dt><dd>{formatPrice(total)}</dd></div>
          </dl>
          <Link href="/checkout" className="btn btn-dark mt-8 w-full">Proceed to checkout</Link>
          <Link href="/shop" className="caps mt-5 block text-center underline underline-offset-4">Continue shopping</Link>
        </aside>
      </div>
    </div>
  );
}
