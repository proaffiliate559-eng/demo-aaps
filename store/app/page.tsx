import Link from "next/link";
import { ArrowRight, Leaf, RotateCcw, Truck } from "lucide-react";
import { CATEGORIES } from "@/lib/products";
import { listProducts } from "@/lib/db";
import { ProductCard } from "@/components/ProductCard";
import { Newsletter } from "@/components/Newsletter";
import { BRAND } from "@/lib/brand";

export const dynamic = "force-dynamic";

export default async function Home() {
  const arrivals = (await listProducts()).slice(0, 4);
  return (
    <>
      {/* Hero */}
      <section className="relative h-[calc(100svh-104px)] min-h-[560px] overflow-hidden bg-[#E5DACA]">
        <div className="absolute inset-0 bg-[url('/images/hero.jpg')] bg-cover bg-center" />
        <div className="absolute inset-0 bg-gradient-to-t from-ink/70 via-ink/30 to-ink/5 md:bg-gradient-to-r md:from-ink/55 md:via-ink/20 md:to-transparent" />
        <div className="relative mx-auto flex h-full max-w-[1440px] flex-col justify-end px-4 pb-16 text-ivory md:px-10 md:pb-24">
          <p className="caps">Autumn / Winter 2026</p>
          <h1 className="mt-4 max-w-3xl font-serif text-[56px] font-light leading-[0.95] md:text-[96px]">The art of<br />quiet dressing</h1>
          <p className="mt-6 max-w-md text-[17px] text-ivory/85">Natural fabrics, honest tailoring, and pieces made to be worn for years — not seasons.</p>
          <div className="mt-10 flex flex-wrap gap-3">
            <Link href="/shop?category=women" className="btn btn-light">Shop women</Link>
            <Link href="/shop?category=men" className="btn border border-ivory text-ivory hover:bg-ivory hover:text-ink">Shop men</Link>
          </div>
        </div>
      </section>

      {/* Categories */}
      <section className="mx-auto max-w-[1440px] px-4 py-20 md:px-10 md:py-28">
        <div className="flex items-end justify-between">
          <h2 className="font-serif text-4xl md:text-5xl">Shop by category</h2>
          <Link href="/shop" className="caps hidden items-center gap-2 hover:text-accent sm:flex">View all <ArrowRight size={14} /></Link>
        </div>
        <div className="mt-10 grid grid-cols-2 gap-3 md:grid-cols-4 md:gap-5">
          {CATEGORIES.map((c) => (
            <Link key={c.id} href={`/shop?category=${c.id}`} className="group relative flex aspect-[4/5] flex-col justify-end p-5 md:p-7" style={{ background: c.tone }}>
              <span className="font-serif text-3xl md:text-4xl">{c.label}</span>
              <span className="mt-1 text-sm text-stone">{c.blurb}</span>
              <ArrowRight className="absolute right-5 top-5 transition-transform group-hover:translate-x-1" size={18} strokeWidth={1.5} />
            </Link>
          ))}
        </div>
      </section>

      {/* New arrivals */}
      <section className="mx-auto max-w-[1440px] px-4 md:px-10">
        <div className="flex items-end justify-between">
          <div>
            <p className="caps text-accent">Just in</p>
            <h2 className="mt-2 font-serif text-4xl md:text-5xl">New arrivals</h2>
          </div>
          <Link href="/shop" className="caps flex items-center gap-2 hover:text-accent">Shop all <ArrowRight size={14} /></Link>
        </div>
        {arrivals.length === 0 && <p className="mt-10 text-stone">New products are coming soon.</p>}
        <div className="mt-10 grid grid-cols-2 gap-x-3 gap-y-10 md:grid-cols-4 md:gap-x-5">
          {arrivals.map((p) => <ProductCard key={p.slug} product={p} />)}
        </div>
      </section>

      {/* Editorial */}
      <section className="mx-auto mt-24 grid max-w-[1440px] md:mt-32 md:grid-cols-2">
        <div className="aspect-[4/5] bg-[#D9CDBB] bg-[url('/images/coat.jpg')] bg-cover bg-center md:aspect-auto" />
        <div className="flex flex-col justify-center bg-sand px-6 py-16 md:px-20 md:py-28">
          <p className="caps text-accent">The Outerwear Edit</p>
          <h2 className="mt-4 font-serif text-5xl font-light leading-[1.05] md:text-6xl">Coats made<br />for a lifetime</h2>
          <p className="mt-6 max-w-md text-[17px] leading-relaxed text-stone">
            Italian wool, cupro linings and hand-finished details. Our coats are cut to layer over everything and to look better every winter you wear them.
          </p>
          <Link href="/shop?category=outerwear" className="btn btn-dark mt-10 self-start">Discover outerwear</Link>
        </div>
      </section>

      {/* Values */}
      <section className="mx-auto grid max-w-[1440px] gap-10 px-4 py-20 md:grid-cols-3 md:px-10 md:py-28">
        {[
          { icon: Leaf, t: "Natural fabrics", d: "Linen, merino, cashmere and organic cotton — chosen for how they wear and age." },
          { icon: Truck, t: `Free shipping over ₹${BRAND.freeShippingOver.toLocaleString("en-IN")}`, d: "Delivered across India in 3–6 working days. Cash on delivery available." },
          { icon: RotateCcw, t: "15-day easy returns", d: "Not quite right? Free size exchanges and hassle-free returns." },
        ].map(({ icon: Icon, t, d }) => (
          <div key={t} className="border-t border-line pt-8">
            <Icon size={24} strokeWidth={1.25} />
            <h3 className="mt-5 font-serif text-2xl">{t}</h3>
            <p className="mt-2 text-[15px] text-stone">{d}</p>
          </div>
        ))}
      </section>

      {/* Newsletter */}
      <section className="mx-auto max-w-[1440px] px-4 md:px-10">
        <div className="flex flex-col items-center bg-sand px-6 py-16 text-center md:py-24">
          <h2 className="font-serif text-4xl md:text-5xl">Join the {BRAND.name} list</h2>
          <p className="mt-4 max-w-md text-stone">New collections, private sales and 10% off your first order.</p>
          <div className="mt-8 w-full max-w-md"><Newsletter /></div>
        </div>
      </section>
    </>
  );
}
