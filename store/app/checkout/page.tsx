"use client";

import Link from "next/link";
import { useRouter } from "next/navigation";
import { useState } from "react";
import { Lock } from "lucide-react";
import { useCart } from "@/lib/cart";
import { formatPrice } from "@/lib/products";
import { totals } from "@/lib/totals";
import { ProductImage } from "@/components/ProductImage";

const PAY = [
  { id: "upi", label: "UPI", hint: "GPay, PhonePe, Paytm" },
  { id: "card", label: "Credit / Debit card", hint: "Visa, Mastercard, RuPay" },
  { id: "cod", label: "Cash on delivery", hint: "Pay when it arrives" },
];

export default function Checkout() {
  const { lines, subtotal, clear } = useCart();
  const router = useRouter();
  const [code, setCode] = useState("");
  const [applied, setApplied] = useState("");
  const [pay, setPay] = useState("upi");
  const [busy, setBusy] = useState(false);
  const { discount, shipping, total } = totals(subtotal, applied);

  if (lines.length === 0) {
    return (
      <div className="mx-auto flex max-w-xl flex-col items-center px-4 py-32 text-center">
        <h1 className="font-serif text-5xl">Nothing to check out</h1>
        <Link href="/shop" className="btn btn-dark mt-10">Shop the collection</Link>
      </div>
    );
  }

  function submit(e: React.FormEvent) {
    e.preventDefault();
    setBusy(true);
    // Demo order: connect a payment gateway (e.g. Razorpay) here before going live.
    const id = "AUR" + Math.floor(100000 + Math.random() * 900000);
    setTimeout(() => { clear(); router.push(`/checkout/success?order=${id}`); }, 700);
  }

  const F = ({ id, label, type = "text", auto, span = false, pattern }: { id: string; label: string; type?: string; auto?: string; span?: boolean; pattern?: string }) => (
    <div className={span ? "md:col-span-2" : ""}>
      <label htmlFor={id} className="mb-1.5 block text-sm">{label}</label>
      <input id={id} name={id} type={type} autoComplete={auto} required pattern={pattern} className="field" />
    </div>
  );

  return (
    <div className="mx-auto max-w-[1440px] px-4 py-12 md:px-10 md:py-16">
      <h1 className="font-serif text-5xl font-light md:text-6xl">Checkout</h1>
      <form onSubmit={submit} className="mt-10 grid gap-12 lg:grid-cols-[1fr_440px]">
        <div className="space-y-12">
          <section>
            <h2 className="caps">1 · Contact</h2>
            <div className="mt-5 grid gap-4 md:grid-cols-2">
              {F({ id: "email", label: "Email", type: "email", auto: "email" })}
              {F({ id: "phone", label: "Mobile number", type: "tel", auto: "tel", pattern: "[0-9+ ]{10,14}" })}
            </div>
          </section>
          <section>
            <h2 className="caps">2 · Shipping address</h2>
            <div className="mt-5 grid gap-4 md:grid-cols-2">
              {F({ id: "first", label: "First name", auto: "given-name" })}
              {F({ id: "last", label: "Last name", auto: "family-name" })}
              {F({ id: "address", label: "Address", auto: "street-address", span: true })}
              {F({ id: "city", label: "City", auto: "address-level2" })}
              {F({ id: "state", label: "State", auto: "address-level1" })}
              {F({ id: "pin", label: "PIN code", auto: "postal-code", pattern: "[0-9]{6}" })}
            </div>
          </section>
          <section>
            <h2 className="caps">3 · Payment</h2>
            <div className="mt-5 divide-y divide-line border border-line bg-white">
              {PAY.map((p) => (
                <label key={p.id} className="flex cursor-pointer items-center gap-4 px-5 py-4">
                  <input type="radio" name="pay" value={p.id} checked={pay === p.id} onChange={() => setPay(p.id)} className="h-4 w-4 accent-[#141414]" />
                  <span className="flex-1">{p.label}</span>
                  <span className="text-sm text-stone">{p.hint}</span>
                </label>
              ))}
            </div>
          </section>
        </div>

        <aside className="h-fit bg-sand p-8 lg:sticky lg:top-32">
          <h2 className="font-serif text-3xl">Order summary</h2>
          <ul className="mt-6 space-y-4">
            {lines.map((l) => (
              <li key={`${l.slug}-${l.size}-${l.color}`} className="flex gap-4">
                <div className="relative">
                  <ProductImage product={l.product} className="aspect-[3/4] w-16" />
                  <span className="absolute -right-2 -top-2 flex h-5 w-5 items-center justify-center rounded-full bg-ink text-[11px] text-ivory">{l.qty}</span>
                </div>
                <div className="flex-1 text-sm"><div>{l.product.name}</div><div className="text-stone">{l.color} · {l.size}</div></div>
                <div className="text-sm">{formatPrice(l.product.price * l.qty)}</div>
              </li>
            ))}
          </ul>
          <div className="mt-6 flex gap-2">
            <label htmlFor="code" className="sr-only">Discount code</label>
            <input id="code" value={code} onChange={(e) => setCode(e.target.value)} placeholder="Discount code" className="field h-11" />
            <button type="button" onClick={() => setApplied(code)} className="btn btn-outline h-11 px-5">Apply</button>
          </div>
          {applied && !discount && <p className="mt-2 text-sm text-sale">This code is not valid.</p>}
          <dl className="mt-6 space-y-3 text-[15px]">
            <div className="flex justify-between"><dt>Subtotal</dt><dd>{formatPrice(subtotal)}</dd></div>
            {discount > 0 && <div className="flex justify-between text-accent"><dt>Discount ({applied.toUpperCase()})</dt><dd>−{formatPrice(discount)}</dd></div>}
            <div className="flex justify-between"><dt>Shipping</dt><dd>{shipping ? formatPrice(shipping) : "Free"}</dd></div>
            <div className="flex justify-between border-t border-ink/15 pt-4 text-lg"><dt>Total</dt><dd>{formatPrice(total)}</dd></div>
          </dl>
          <button disabled={busy} className="btn btn-dark mt-8 w-full"><Lock size={14} /> {busy ? "Placing order…" : `Place order · ${formatPrice(total)}`}</button>
          <p className="mt-3 text-center text-xs text-stone">Secure checkout · Free 15-day returns</p>
        </aside>
      </form>
    </div>
  );
}
